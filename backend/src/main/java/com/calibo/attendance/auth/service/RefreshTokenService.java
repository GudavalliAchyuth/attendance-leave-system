package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.config.AuthProperties;
import com.calibo.attendance.auth.entity.RefreshToken;
import com.calibo.attendance.auth.model.IssuedRefreshToken;
import com.calibo.attendance.auth.repository.RefreshTokenRepository;

import com.calibo.attendance.common.exception.UnauthorizedException;

import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

@Service
public class RefreshTokenService {

    private static final String INVALID_TOKEN_MESSAGE =
            "Invalid or expired refresh token";

    private final RefreshTokenRepository
            refreshTokenRepository;

    private final UserRepository userRepository;

    private final SecureTokenService secureTokenService;

    private final TokenHashService tokenHashService;

    private final AuthProperties authProperties;

    private final Clock clock;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            UserRepository userRepository,
            SecureTokenService secureTokenService,
            TokenHashService tokenHashService,
            AuthProperties authProperties,
            Clock clock) {

        this.refreshTokenRepository =
                Objects.requireNonNull(
                        refreshTokenRepository
                );

        this.userRepository =
                Objects.requireNonNull(
                        userRepository
                );

        this.secureTokenService =
                Objects.requireNonNull(
                        secureTokenService
                );

        this.tokenHashService =
                Objects.requireNonNull(
                        tokenHashService
                );

        this.authProperties =
                Objects.requireNonNull(
                        authProperties
                );

        this.clock =
                Objects.requireNonNull(clock);
    }

    /**
     * Issues a new refresh token for an active user.
     */
    @Transactional
    public IssuedRefreshToken issueToken(
            Long userId) {

        User user = lockActiveUser(userId);

        return createAndStoreToken(
                user,
                clock.instant()
        );
    }

    /**
     * Validates a refresh token without consuming it.
     *
     * This method alone must not authorize
     * token rotation.
     */
    @Transactional(readOnly = true)
    public Long validateAndGetUserId(
            String rawToken) {

        String tokenHash =
                tokenHashService.hashToken(
                        rawToken
                );

        RefreshToken refreshToken =
                refreshTokenRepository
                        .findByTokenHash(tokenHash)
                        .orElseThrow(
                                this::invalidToken
                        );

        if (!refreshToken.isUsable(
                clock.instant()
        )) {

            throw invalidToken();
        }

        return refreshToken.getUser().getId();
    }

    /**
     * Atomically consumes an existing refresh token
     * and issues a replacement.
     */
    @Transactional
    public IssuedRefreshToken rotateToken(
            String rawToken) {

        String tokenHash =
                tokenHashService.hashToken(
                        rawToken
                );

        RefreshToken existingToken =
                refreshTokenRepository
                        .findByTokenHash(tokenHash)
                        .orElseThrow(
                                this::invalidToken
                        );

        Long userId =
                existingToken.getUser().getId();

        /*
         * Lock the account before modifying
         * any refresh token records.
         */
        lockActiveUser(userId);

        Instant currentTime = clock.instant();

        /*
         * The conditional database update is the
         * authoritative single-use token check.
         */
        int consumed =
                refreshTokenRepository
                        .consumeForRotation(
                                tokenHash,
                                currentTime
                        );

        if (consumed != 1) {

            throw invalidToken();
        }

        /*
         * consumeForRotation clears the persistence
         * context. Reload the user before creating
         * the replacement token.
         *
         * The database account lock remains held
         * until the transaction completes.
         */
        User user = lockActiveUser(userId);

        return createAndStoreToken(
                user,
                clock.instant()
        );
    }

    /**
     * Returns the configured refresh token lifetime.
     */
    public long getRefreshTokenExpirationSeconds() {

        return authProperties
                .refreshTokenExpiration()
                .toSeconds();
    }

    /**
     * Locks and validates an active user account.
     */
    private User lockActiveUser(Long userId) {

        if (userId == null || userId <= 0) {

            throw invalidToken();
        }

        User user = userRepository
                .findByIdForUpdate(userId)
                .orElseThrow(this::invalidToken);

        if (!user.isActive()) {

            throw invalidToken();
        }

        return user;
    }

    /**
     * Creates a refresh token and persists
     * only its SHA-256 hash.
     */
    private IssuedRefreshToken createAndStoreToken(
            User user,
            Instant issuedAt) {

        String rawToken =
                secureTokenService.generateToken();

        String tokenHash =
                tokenHashService.hashToken(rawToken);

        Instant expiresAt = issuedAt.plus(
                authProperties.refreshTokenExpiration()
        );

        RefreshToken refreshToken =
                new RefreshToken(
                        user,
                        tokenHash,
                        expiresAt,
                        issuedAt
                );

        refreshTokenRepository.save(
                refreshToken
        );

        return new IssuedRefreshToken(
                rawToken,
                expiresAt
        );
    }

    private UnauthorizedException invalidToken() {

        return new UnauthorizedException(
                INVALID_TOKEN_MESSAGE
        );
    }
}