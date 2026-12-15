package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.config.AuthProperties;
import com.calibo.attendance.auth.entity.RefreshToken;
import com.calibo.attendance.auth.model.IssuedRefreshToken;
import com.calibo.attendance.auth.repository.RefreshTokenRepository;

import com.calibo.attendance.common.exception.UnauthorizedException;

import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.security.SecureRandom;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RefreshTokenServiceTest {

    private static final Long USER_ID = 100L;

    private static final Instant NOW =
            Instant.parse("2026-12-15T10:00:00Z");

    private static final Duration EXPIRATION =
            Duration.ofDays(7);

    private RefreshTokenRepository
            refreshTokenRepository;

    private UserRepository userRepository;

    private SecureTokenService secureTokenService;

    private TokenHashService tokenHashService;

    private RefreshTokenService refreshTokenService;

    private User user;

    @BeforeEach
    void setUp() {

        refreshTokenRepository =
                mock(RefreshTokenRepository.class);

        userRepository =
                mock(UserRepository.class);

        secureTokenService =
                new SecureTokenService(
                        new SecureRandom()
                );

        tokenHashService =
                new TokenHashService(
                        secureTokenService
                );

        AuthProperties properties =
                new AuthProperties(
                        12,
                        EXPIRATION,
                        "attendance_refresh",
                        false,
                        "Strict",
                        List.of("http://localhost:5173")
                );

        Clock clock = Clock.fixed(
                NOW,
                ZoneOffset.UTC
        );

        refreshTokenService =
                new RefreshTokenService(
                        refreshTokenRepository,
                        userRepository,
                        secureTokenService,
                        tokenHashService,
                        properties,
                        clock
                );

        user = mock(User.class);

        when(user.getId())
                .thenReturn(USER_ID);

        when(user.isActive())
                .thenReturn(true);
    }

    private void allowUserLock() {

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(user));
    }

    private String createExistingToken(
            boolean usable) {

        String rawToken =
                secureTokenService.generateToken();

        String hash =
                tokenHashService.hashToken(rawToken);

        RefreshToken token =
                mock(RefreshToken.class);

        when(token.getUser())
                .thenReturn(user);

        when(token.isUsable(NOW))
                .thenReturn(usable);

        when(refreshTokenRepository.findByTokenHash(hash))
                .thenReturn(Optional.of(token));

        return rawToken;
    }

    @Test
    void shouldIssueRefreshToken() {

        allowUserLock();

        IssuedRefreshToken result =
                refreshTokenService.issueToken(USER_ID);

        assertNotNull(result);

        assertTrue(
                secureTokenService.isValidTokenFormat(
                        result.rawToken()
                )
        );
    }

    @Test
    void shouldSetCorrectExpiration() {

        allowUserLock();

        IssuedRefreshToken result =
                refreshTokenService.issueToken(USER_ID);

        assertEquals(
                NOW.plus(EXPIRATION),
                result.expiresAt()
        );
    }

    @Test
    void shouldStoreHashInsteadOfRawToken() {

        allowUserLock();

        IssuedRefreshToken result =
                refreshTokenService.issueToken(USER_ID);

        ArgumentCaptor<RefreshToken> captor =
                ArgumentCaptor.forClass(
                        RefreshToken.class
                );

        verify(refreshTokenRepository)
                .save(captor.capture());

        RefreshToken storedToken =
                captor.getValue();

        assertEquals(
                tokenHashService.hashToken(
                        result.rawToken()
                ),
                storedToken.getTokenHash()
        );

        assertNotEquals(
                result.rawToken(),
                storedToken.getTokenHash()
        );
    }

    @Test
    void shouldAssociateTokenWithCorrectUser() {

        allowUserLock();

        refreshTokenService.issueToken(USER_ID);

        ArgumentCaptor<RefreshToken> captor =
                ArgumentCaptor.forClass(
                        RefreshToken.class
                );

        verify(refreshTokenRepository)
                .save(captor.capture());

        assertEquals(
                USER_ID,
                captor.getValue()
                        .getUser()
                        .getId()
        );
    }

    @Test
    void shouldStoreCorrectExpiration() {

        allowUserLock();

        refreshTokenService.issueToken(USER_ID);

        ArgumentCaptor<RefreshToken> captor =
                ArgumentCaptor.forClass(
                        RefreshToken.class
                );

        verify(refreshTokenRepository)
                .save(captor.capture());

        assertEquals(
                NOW.plus(EXPIRATION),
                captor.getValue().getExpiresAt()
        );
    }

    @Test
    void shouldIssueInitiallyUnrevokedToken() {

        allowUserLock();

        refreshTokenService.issueToken(USER_ID);

        ArgumentCaptor<RefreshToken> captor =
                ArgumentCaptor.forClass(
                        RefreshToken.class
                );

        verify(refreshTokenRepository)
                .save(captor.capture());

        assertFalse(
                captor.getValue().isRevoked()
        );
    }

    @Test
    void shouldGenerateDifferentRefreshTokens() {

        allowUserLock();

        IssuedRefreshToken first =
                refreshTokenService.issueToken(USER_ID);

        IssuedRefreshToken second =
                refreshTokenService.issueToken(USER_ID);

        assertNotEquals(
                first.rawToken(),
                second.rawToken()
        );

        verify(refreshTokenRepository, times(2))
                .save(any(RefreshToken.class));
    }

    @Test
    void shouldLockUserBeforeIssuingToken() {

        allowUserLock();

        refreshTokenService.issueToken(USER_ID);

        InOrder order = inOrder(
                userRepository,
                refreshTokenRepository
        );

        order.verify(userRepository)
                .findByIdForUpdate(USER_ID);

        order.verify(refreshTokenRepository)
                .save(any(RefreshToken.class));
    }

    @Test
    void shouldRejectUnknownUser() {

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                UnauthorizedException.class,
                () -> refreshTokenService.issueToken(USER_ID)
        );

        verify(refreshTokenRepository, never())
                .save(any());
    }

    @Test
    void shouldRejectInactiveUser() {

        allowUserLock();

        when(user.isActive())
                .thenReturn(false);

        assertThrows(
                UnauthorizedException.class,
                () -> refreshTokenService.issueToken(USER_ID)
        );

        verify(refreshTokenRepository, never())
                .save(any());
    }

    @Test
    void shouldRejectNullUserId() {

        assertThrows(
                UnauthorizedException.class,
                () -> refreshTokenService.issueToken(null)
        );

        verifyNoInteractions(
                userRepository,
                refreshTokenRepository
        );
    }

    @Test
    void shouldRejectZeroUserId() {

        assertThrows(
                UnauthorizedException.class,
                () -> refreshTokenService.issueToken(0L)
        );

        verifyNoInteractions(
                userRepository,
                refreshTokenRepository
        );
    }

    @Test
    void shouldRejectNegativeUserId() {

        assertThrows(
                UnauthorizedException.class,
                () -> refreshTokenService.issueToken(-1L)
        );

        verifyNoInteractions(
                userRepository,
                refreshTokenRepository
        );
    }

    @Test
    void shouldValidateExistingToken() {

        String rawToken =
                createExistingToken(true);

        assertEquals(
                USER_ID,
                refreshTokenService
                        .validateAndGetUserId(rawToken)
        );
    }

    @Test
    void shouldRejectUnknownToken() {

        String rawToken =
                secureTokenService.generateToken();

        when(refreshTokenRepository.findByTokenHash(
                tokenHashService.hashToken(rawToken)
        )).thenReturn(Optional.empty());

        assertThrows(
                UnauthorizedException.class,
                () -> refreshTokenService
                        .validateAndGetUserId(rawToken)
        );
    }

    @Test
    void shouldRejectUnusableToken() {

        String rawToken =
                createExistingToken(false);

        assertThrows(
                UnauthorizedException.class,
                () -> refreshTokenService
                        .validateAndGetUserId(rawToken)
        );
    }

    @Test
    void shouldRejectMalformedToken() {

        assertThrows(
                UnauthorizedException.class,
                () -> refreshTokenService
                        .validateAndGetUserId("invalid-token")
        );

        verifyNoInteractions(refreshTokenRepository);
    }

    @Test
    void shouldRejectNullToken() {

        assertThrows(
                UnauthorizedException.class,
                () -> refreshTokenService
                        .validateAndGetUserId(null)
        );

        verifyNoInteractions(refreshTokenRepository);
    }

    @Test
    void shouldNotConsumeTokenDuringValidation() {

        String rawToken =
                createExistingToken(true);

        refreshTokenService
                .validateAndGetUserId(rawToken);

        verify(refreshTokenRepository, never())
                .consumeForRotation(
                        anyString(),
                        any(Instant.class)
                );

        verify(refreshTokenRepository, never())
                .save(any());
    }

    @Test
    void shouldRotateValidToken() {

        allowUserLock();

        String rawToken =
                createExistingToken(true);

        String oldHash =
                tokenHashService.hashToken(rawToken);

        when(refreshTokenRepository.consumeForRotation(
                oldHash,
                NOW
        )).thenReturn(1);

        IssuedRefreshToken replacement =
                refreshTokenService.rotateToken(rawToken);

        assertNotNull(replacement);

        assertNotEquals(
                rawToken,
                replacement.rawToken()
        );

        assertEquals(
                NOW.plus(EXPIRATION),
                replacement.expiresAt()
        );

        verify(refreshTokenRepository)
                .consumeForRotation(oldHash, NOW);

        verify(refreshTokenRepository)
                .save(any(RefreshToken.class));
    }

    @Test
    void shouldConsumeOldTokenBeforeSavingReplacement() {

        allowUserLock();

        String rawToken =
                createExistingToken(true);

        String oldHash =
                tokenHashService.hashToken(rawToken);

        when(refreshTokenRepository.consumeForRotation(
                oldHash,
                NOW
        )).thenReturn(1);

        refreshTokenService.rotateToken(rawToken);

        InOrder order = inOrder(
                userRepository,
                refreshTokenRepository
        );

        order.verify(refreshTokenRepository)
                .findByTokenHash(oldHash);

        order.verify(userRepository)
                .findByIdForUpdate(USER_ID);

        order.verify(refreshTokenRepository)
                .consumeForRotation(oldHash, NOW);

        order.verify(userRepository)
                .findByIdForUpdate(USER_ID);

        order.verify(refreshTokenRepository)
                .save(any(RefreshToken.class));
    }

    @Test
    void shouldRejectAlreadyConsumedToken() {

        allowUserLock();

        String rawToken =
                createExistingToken(true);

        when(refreshTokenRepository.consumeForRotation(
                tokenHashService.hashToken(rawToken),
                NOW
        )).thenReturn(0);

        assertThrows(
                UnauthorizedException.class,
                () -> refreshTokenService.rotateToken(
                        rawToken
                )
        );

        verify(refreshTokenRepository, never())
                .save(any());
    }

    @Test
    void shouldRejectRotationForInactiveUser() {

        allowUserLock();

        String rawToken =
                createExistingToken(true);

        when(user.isActive())
                .thenReturn(false);

        assertThrows(
                UnauthorizedException.class,
                () -> refreshTokenService.rotateToken(
                        rawToken
                )
        );

        verify(refreshTokenRepository, never())
                .consumeForRotation(
                        anyString(),
                        any(Instant.class)
                );

        verify(refreshTokenRepository, never())
                .save(any());
    }

    @Test
    void shouldRejectRotationForUnknownToken() {

        String rawToken =
                secureTokenService.generateToken();

        when(refreshTokenRepository.findByTokenHash(
                tokenHashService.hashToken(rawToken)
        )).thenReturn(Optional.empty());

        assertThrows(
                UnauthorizedException.class,
                () -> refreshTokenService.rotateToken(
                        rawToken
                )
        );

        verifyNoInteractions(userRepository);

        verify(refreshTokenRepository, never())
                .save(any());
    }

    @Test
    void shouldRejectMalformedTokenDuringRotation() {

        assertThrows(
                UnauthorizedException.class,
                () -> refreshTokenService.rotateToken(
                        "malformed-token"
                )
        );

        verifyNoInteractions(
                userRepository,
                refreshTokenRepository
        );
    }

    @Test
    void shouldReturnExpirationInSeconds() {

        assertEquals(
                604800L,
                refreshTokenService
                        .getRefreshTokenExpirationSeconds()
        );
    }

    @Test
    void shouldProtectRawTokenInToString() {

        allowUserLock();

        IssuedRefreshToken result =
                refreshTokenService.issueToken(USER_ID);

        assertFalse(
                result.toString()
                        .contains(result.rawToken())
        );
    }
}