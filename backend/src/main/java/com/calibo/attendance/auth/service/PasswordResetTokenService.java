
package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.entity.PasswordResetToken;
import com.calibo.attendance.auth.repository.PasswordResetTokenRepository;

import com.calibo.attendance.common.exception.UnauthorizedException;

import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

@Service
public class PasswordResetTokenService {

    private static final Duration TOKEN_LIFETIME =
            Duration.ofMinutes(15);

    private static final String INVALID_TOKEN_MESSAGE =
            "Invalid or expired password reset token";

    private final PasswordResetTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final SecureTokenService secureTokenService;
    private final TokenHashService tokenHashService;
    private final Clock clock;

    public PasswordResetTokenService(
            PasswordResetTokenRepository tokenRepository,
            UserRepository userRepository,
            SecureTokenService secureTokenService,
            TokenHashService tokenHashService,
            Clock clock) {

        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.secureTokenService = secureTokenService;
        this.tokenHashService = tokenHashService;
        this.clock = clock;
    }

    @Transactional
    public IssuedResetToken issueToken(Long userId) {

        User user = lockActiveUser(userId);

        Instant now = clock.instant();

        // Remove previously issued unused reset tokens.
        tokenRepository.deleteUnusedTokensByUserId(userId);

        // Reload after the repository clears the context.
        user = lockActiveUser(userId);

        String rawToken =
                secureTokenService.generateToken();

        String tokenHash =
                tokenHashService.hashToken(rawToken);

        Instant expiresAt =
                now.plus(TOKEN_LIFETIME);

        PasswordResetToken token =
                new PasswordResetToken(
                        user,
                        tokenHash,
                        expiresAt,
                        now);

        tokenRepository.saveAndFlush(token);

        return new IssuedResetToken(
                rawToken,
                expiresAt);
    }

    @Transactional
    public Long consumeToken(String rawToken) {

        String tokenHash =
                tokenHashService.hashToken(rawToken);

        PasswordResetToken token =
                tokenRepository.findByTokenHash(tokenHash)
                        .orElseThrow(this::invalidToken);

        Long userId = token.getUser().getId();

        // Lock account before modifying token records.
        lockActiveUser(userId);

        int consumed =
                tokenRepository.consumeToken(
                        tokenHash,
                        clock.instant());

        if (consumed != 1) {
            throw invalidToken();
        }

        // Invalidate any remaining unused reset tokens.
        tokenRepository.deleteUnusedTokensByUserId(userId);

        return userId;
    }

    @Transactional
    public void invalidateUnusedTokens(Long userId) {

        lockActiveUser(userId);

        tokenRepository.deleteUnusedTokensByUserId(userId);
    }

    @Transactional
    public int deleteExpiredTokens() {

        return tokenRepository.deleteExpiredTokens(
                clock.instant());
    }

    private User lockActiveUser(Long userId) {

        User user =
                userRepository.findByIdForUpdate(userId)
                        .orElseThrow(this::invalidToken);

        if (!user.isActive()) {
            throw invalidToken();
        }

        return user;
    }

    private UnauthorizedException invalidToken() {

        return new UnauthorizedException(
                INVALID_TOKEN_MESSAGE);
    }

    public record IssuedResetToken(
            String rawToken,
            Instant expiresAt) {

        @Override
        public String toString() {

            return "IssuedResetToken[REDACTED]";
        }
    }
}
