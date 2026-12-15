package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.entity.RefreshToken;
import com.calibo.attendance.auth.repository.RefreshTokenRepository;

import com.calibo.attendance.common.exception.ResourceNotFoundException;

import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.InOrder;

import java.security.SecureRandom;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TokenRevocationServiceTest {

    private static final Long USER_ID = 100L;

    private static final Instant NOW =
            Instant.parse("2026-12-15T10:00:00Z");

    private RefreshTokenRepository
            refreshTokenRepository;

    private UserRepository userRepository;

    private SecureTokenService secureTokenService;

    private TokenHashService tokenHashService;

    private TokenRevocationService
            tokenRevocationService;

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

        Clock clock = Clock.fixed(
                NOW,
                ZoneOffset.UTC
        );

        tokenRevocationService =
                new TokenRevocationService(
                        refreshTokenRepository,
                        userRepository,
                        secureTokenService,
                        tokenHashService,
                        clock
                );

        user = mock(User.class);

        when(user.getId())
                .thenReturn(USER_ID);
    }

    private void allowUserLock() {

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(user));
    }

    private String createExistingToken() {

        String rawToken =
                secureTokenService.generateToken();

        String hash =
                tokenHashService.hashToken(rawToken);

        RefreshToken token =
                mock(RefreshToken.class);

        when(token.getUser())
                .thenReturn(user);

        when(refreshTokenRepository.findByTokenHash(hash))
                .thenReturn(Optional.of(token));

        return rawToken;
    }

    @Test
    void shouldRevokeValidRefreshToken() {

        allowUserLock();

        String rawToken =
                createExistingToken();

        String hash =
                tokenHashService.hashToken(rawToken);

        when(refreshTokenRepository.revokeToken(
                hash,
                NOW
        )).thenReturn(1);

        assertDoesNotThrow(
                () -> tokenRevocationService
                        .revokeRefreshToken(rawToken)
        );

        verify(refreshTokenRepository)
                .revokeToken(hash, NOW);
    }

    @Test
    void shouldUseHashedTokenForRevocation() {

        allowUserLock();

        String rawToken =
                createExistingToken();

        String hash =
                tokenHashService.hashToken(rawToken);

        tokenRevocationService
                .revokeRefreshToken(rawToken);

        verify(refreshTokenRepository)
                .findByTokenHash(hash);

        verify(refreshTokenRepository)
                .revokeToken(hash, NOW);

        verify(refreshTokenRepository, never())
                .revokeToken(rawToken, NOW);
    }

    @Test
    void shouldLockUserBeforeRevocation() {

        allowUserLock();

        String rawToken =
                createExistingToken();

        String hash =
                tokenHashService.hashToken(rawToken);

        tokenRevocationService
                .revokeRefreshToken(rawToken);

        InOrder order = inOrder(
                refreshTokenRepository,
                userRepository
        );

        order.verify(refreshTokenRepository)
                .findByTokenHash(hash);

        order.verify(userRepository)
                .findByIdForUpdate(USER_ID);

        order.verify(refreshTokenRepository)
                .revokeToken(hash, NOW);
    }

    @Test
    void shouldAllowLogoutWithNullToken() {

        assertDoesNotThrow(
                () -> tokenRevocationService
                        .revokeRefreshToken(null)
        );

        verifyNoInteractions(
                refreshTokenRepository,
                userRepository
        );
    }

    @Test
    void shouldAllowLogoutWithEmptyToken() {

        assertDoesNotThrow(
                () -> tokenRevocationService
                        .revokeRefreshToken("")
        );

        verifyNoInteractions(
                refreshTokenRepository,
                userRepository
        );
    }

    @Test
    void shouldAllowLogoutWithBlankToken() {

        assertDoesNotThrow(
                () -> tokenRevocationService
                        .revokeRefreshToken("   ")
        );

        verifyNoInteractions(
                refreshTokenRepository,
                userRepository
        );
    }

    @Test
    void shouldAllowLogoutWithMalformedToken() {

        assertDoesNotThrow(
                () -> tokenRevocationService
                        .revokeRefreshToken("invalid-token")
        );

        verifyNoInteractions(
                refreshTokenRepository,
                userRepository
        );
    }

    @Test
    void shouldAllowLogoutWithUnknownToken() {

        String rawToken =
                secureTokenService.generateToken();

        String hash =
                tokenHashService.hashToken(rawToken);

        when(refreshTokenRepository.findByTokenHash(hash))
                .thenReturn(Optional.empty());

        assertDoesNotThrow(
                () -> tokenRevocationService
                        .revokeRefreshToken(rawToken)
        );

        verifyNoInteractions(userRepository);

        verify(refreshTokenRepository, never())
                .revokeToken(
                        anyString(),
                        any(Instant.class)
                );
    }

    @Test
    void shouldAllowLogoutWithAlreadyRevokedToken() {

        allowUserLock();

        String rawToken =
                createExistingToken();

        String hash =
                tokenHashService.hashToken(rawToken);

        when(refreshTokenRepository.revokeToken(
                hash,
                NOW
        )).thenReturn(0);

        assertDoesNotThrow(
                () -> tokenRevocationService
                        .revokeRefreshToken(rawToken)
        );
    }

    @Test
    void shouldAllowRepeatedLogout() {

        allowUserLock();

        String rawToken =
                createExistingToken();

        String hash =
                tokenHashService.hashToken(rawToken);

        when(refreshTokenRepository.revokeToken(
                hash,
                NOW
        )).thenReturn(1, 0);

        assertDoesNotThrow(
                () -> tokenRevocationService
                        .revokeRefreshToken(rawToken)
        );

        assertDoesNotThrow(
                () -> tokenRevocationService
                        .revokeRefreshToken(rawToken)
        );

        verify(refreshTokenRepository, times(2))
                .revokeToken(hash, NOW);
    }

    @Test
    void shouldAllowLogoutWhenUserNoLongerExists() {

        String rawToken =
                createExistingToken();

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.empty());

        assertDoesNotThrow(
                () -> tokenRevocationService
                        .revokeRefreshToken(rawToken)
        );

        verify(refreshTokenRepository, never())
                .revokeToken(
                        anyString(),
                        any(Instant.class)
                );
    }

    @Test
    void shouldAllowRevocationForInactiveAccount() {

        allowUserLock();

        when(user.isActive())
                .thenReturn(false);

        String rawToken =
                createExistingToken();

        tokenRevocationService
                .revokeRefreshToken(rawToken);

        verify(refreshTokenRepository)
                .revokeToken(
                        tokenHashService.hashToken(rawToken),
                        NOW
                );
    }

    @Test
    void shouldRevokeAllUserTokens() {

        allowUserLock();

        when(refreshTokenRepository.revokeAllUserTokens(
                USER_ID,
                NOW
        )).thenReturn(3);

        int revokedCount =
                tokenRevocationService
                        .revokeAllUserTokens(USER_ID);

        assertEquals(3, revokedCount);

        verify(refreshTokenRepository)
                .revokeAllUserTokens(USER_ID, NOW);
    }

    @Test
    void shouldReturnZeroWhenNoTokensRequireRevocation() {

        allowUserLock();

        when(refreshTokenRepository.revokeAllUserTokens(
                USER_ID,
                NOW
        )).thenReturn(0);

        assertEquals(
                0,
                tokenRevocationService
                        .revokeAllUserTokens(USER_ID)
        );
    }

    @Test
    void shouldLockUserBeforeRevokingAllTokens() {

        allowUserLock();

        tokenRevocationService
                .revokeAllUserTokens(USER_ID);

        InOrder order = inOrder(
                userRepository,
                refreshTokenRepository
        );

        order.verify(userRepository)
                .findByIdForUpdate(USER_ID);

        order.verify(refreshTokenRepository)
                .revokeAllUserTokens(USER_ID, NOW);
    }

    @Test
    void shouldRejectUnknownUserDuringBulkRevocation() {

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> tokenRevocationService
                        .revokeAllUserTokens(USER_ID)
        );

        verifyNoInteractions(refreshTokenRepository);
    }

    @Test
    void shouldRejectNullUserIdDuringBulkRevocation() {

        assertThrows(
                ResourceNotFoundException.class,
                () -> tokenRevocationService
                        .revokeAllUserTokens(null)
        );

        verifyNoInteractions(
                userRepository,
                refreshTokenRepository
        );
    }

    @Test
    void shouldRejectZeroUserIdDuringBulkRevocation() {

        assertThrows(
                ResourceNotFoundException.class,
                () -> tokenRevocationService
                        .revokeAllUserTokens(0L)
        );

        verifyNoInteractions(
                userRepository,
                refreshTokenRepository
        );
    }

    @Test
    void shouldRejectNegativeUserIdDuringBulkRevocation() {

        assertThrows(
                ResourceNotFoundException.class,
                () -> tokenRevocationService
                        .revokeAllUserTokens(-1L)
        );

        verifyNoInteractions(
                userRepository,
                refreshTokenRepository
        );
    }

    @Test
    void shouldDeleteExpiredTokens() {

        when(refreshTokenRepository.deleteExpiredTokens(NOW))
                .thenReturn(5);

        int deletedCount =
                tokenRevocationService
                        .deleteExpiredTokens();

        assertEquals(5, deletedCount);

        verify(refreshTokenRepository)
                .deleteExpiredTokens(NOW);
    }

    @Test
    void shouldReturnZeroWhenNoExpiredTokensExist() {

        when(refreshTokenRepository.deleteExpiredTokens(NOW))
                .thenReturn(0);

        assertEquals(
                0,
                tokenRevocationService
                        .deleteExpiredTokens()
        );
    }

    @Test
    void shouldNotAccessUserRepositoryDuringCleanup() {

        tokenRevocationService
                .deleteExpiredTokens();

        verifyNoInteractions(userRepository);

        verify(refreshTokenRepository)
                .deleteExpiredTokens(NOW);
    }
}