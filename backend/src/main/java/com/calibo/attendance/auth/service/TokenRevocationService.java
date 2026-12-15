package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.entity.RefreshToken;
import com.calibo.attendance.auth.repository.RefreshTokenRepository;

import com.calibo.attendance.common.exception.ResourceNotFoundException;

import com.calibo.attendance.user.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

@Service
public class TokenRevocationService {

    private final RefreshTokenRepository
            refreshTokenRepository;

    private final UserRepository userRepository;

    private final SecureTokenService secureTokenService;

    private final TokenHashService tokenHashService;

    private final Clock clock;

    public TokenRevocationService(
            RefreshTokenRepository refreshTokenRepository,
            UserRepository userRepository,
            SecureTokenService secureTokenService,
            TokenHashService tokenHashService,
            Clock clock) {

        this.refreshTokenRepository =
                refreshTokenRepository;

        this.userRepository =
                userRepository;

        this.secureTokenService =
                secureTokenService;

        this.tokenHashService =
                tokenHashService;

        this.clock =
                clock;
    }

    /**
     * Revokes a single refresh token.
     *
     * Logout is idempotent. Missing, invalid,
     * unknown or already revoked tokens do not
     * cause logout to fail.
     */
    @Transactional
    public void revokeRefreshToken(
            String rawRefreshToken) {

        if (!secureTokenService.isValidTokenFormat(
                rawRefreshToken
        )) {

            return;
        }

        String tokenHash =
                tokenHashService.hashToken(
                        rawRefreshToken
                );

        Optional<RefreshToken> existingToken =
                refreshTokenRepository.findByTokenHash(
                        tokenHash
                );

        if (existingToken.isEmpty()) {

            return;
        }

        Long userId = existingToken
                .get()
                .getUser()
                .getId();

        /*
         * Maintain the same account-first locking
         * order used during refresh token rotation.
         */
        if (userRepository
                .findByIdForUpdate(userId)
                .isEmpty()) {

            return;
        }

        Instant revokedAt = clock.instant();

        refreshTokenRepository.revokeToken(
                tokenHash,
                revokedAt
        );
    }

    /**
     * Revokes all outstanding refresh tokens
     * belonging to a user.
     *
     * Internal operation for trusted services.
     * Calling services must enforce authorization.
     */
    @Transactional
    public int revokeAllUserTokens(
            Long userId) {

        if (userId == null || userId <= 0) {

            throw new ResourceNotFoundException(
                    "User account not found"
            );
        }

        userRepository.findByIdForUpdate(userId)
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "User account not found"
                        )
                );

        return refreshTokenRepository
                .revokeAllUserTokens(
                        userId,
                        clock.instant()
                );
    }

    /**
     * Deletes expired refresh token records.
     *
     * Intended for an authorized maintenance
     * service or scheduled cleanup task.
     */
    @Transactional
    public int deleteExpiredTokens() {

        return refreshTokenRepository
                .deleteExpiredTokens(
                        clock.instant()
                );
    }
}