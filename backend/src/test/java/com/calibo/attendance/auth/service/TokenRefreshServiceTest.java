package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.mapper.AuthMapper;
import com.calibo.attendance.auth.model.IssuedRefreshToken;
import com.calibo.attendance.auth.model.RefreshResult;
import com.calibo.attendance.auth.security.CustomUserDetails;

import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.UnauthorizedException;

import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.time.Instant;
import java.time.Duration;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TokenRefreshServiceTest {

    private static final Long USER_ID = 100L;

    private static final String OLD_REFRESH_TOKEN =
            "A".repeat(43);

    private static final String NEW_REFRESH_TOKEN =
            "B" + "A".repeat(42);

    private static final String NEW_ACCESS_TOKEN =
            "replacement-access-token";

    private static final Instant NOW =
            Instant.parse("2026-12-15T10:00:00Z");

    private RefreshTokenService refreshTokenService;

    private UserRepository userRepository;

    private JwtService jwtService;

    private TokenRefreshService tokenRefreshService;

    private IssuedRefreshToken replacementToken;

    private User user;

    @BeforeEach
    void setUp() {

        refreshTokenService =
                mock(RefreshTokenService.class);

        userRepository =
                mock(UserRepository.class);

        jwtService =
                mock(JwtService.class);

        tokenRefreshService =
                new TokenRefreshService(
                        refreshTokenService,
                        userRepository,
                        jwtService,
                        new AuthMapper()
                );

        replacementToken =
                new IssuedRefreshToken(
                        NEW_REFRESH_TOKEN,
                        NOW.plus(Duration.ofDays(7))
                );
    }

    private void prepareSuccessfulRefresh(Role role) {

        user = mock(User.class);

        when(user.getId())
                .thenReturn(USER_ID);

        when(user.getUsername())
                .thenReturn("attendance_user");

        when(user.getEmail())
                .thenReturn("attendance@example.com");

        when(user.getPasswordHash())
                .thenReturn("test-password-hash");

        when(user.getRole())
                .thenReturn(role);

        when(user.isActive())
                .thenReturn(true);

        when(refreshTokenService.validateAndGetUserId(
                OLD_REFRESH_TOKEN
        )).thenReturn(USER_ID);

        when(refreshTokenService.rotateToken(
                OLD_REFRESH_TOKEN
        )).thenReturn(replacementToken);

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(user));

        when(jwtService.generateAccessToken(
                any(CustomUserDetails.class)
        )).thenReturn(NEW_ACCESS_TOKEN);

        when(jwtService.getAccessTokenExpirationSeconds())
                .thenReturn(900L);
    }

    @Test
    void shouldRefreshValidToken() {

        prepareSuccessfulRefresh(Role.ADMIN);

        RefreshResult result =
                tokenRefreshService.refresh(
                        OLD_REFRESH_TOKEN
                );

        assertNotNull(result);

        assertNotNull(result.response());

        assertNotNull(result.refreshToken());
    }

    @Test
    void shouldReturnReplacementAccessToken() {

        prepareSuccessfulRefresh(Role.ADMIN);

        RefreshResult result =
                tokenRefreshService.refresh(
                        OLD_REFRESH_TOKEN
                );

        assertEquals(
                NEW_ACCESS_TOKEN,
                result.response().accessToken()
        );
    }

    @Test
    void shouldReturnReplacementRefreshToken() {

        prepareSuccessfulRefresh(Role.ADMIN);

        RefreshResult result =
                tokenRefreshService.refresh(
                        OLD_REFRESH_TOKEN
                );

        assertEquals(
                replacementToken,
                result.refreshToken()
        );

        assertNotEquals(
                OLD_REFRESH_TOKEN,
                result.refreshToken().rawToken()
        );
    }

    @Test
    void shouldReturnBearerTokenType() {

        prepareSuccessfulRefresh(Role.ADMIN);

        RefreshResult result =
                tokenRefreshService.refresh(
                        OLD_REFRESH_TOKEN
                );

        assertEquals(
                "Bearer",
                result.response().tokenType()
        );
    }

    @Test
    void shouldReturnAccessTokenExpiration() {

        prepareSuccessfulRefresh(Role.ADMIN);

        RefreshResult result =
                tokenRefreshService.refresh(
                        OLD_REFRESH_TOKEN
                );

        assertEquals(
                900L,
                result.response().expiresIn()
        );
    }

    @Test
    void shouldPreserveRefreshTokenExpiration() {

        prepareSuccessfulRefresh(Role.ADMIN);

        RefreshResult result =
                tokenRefreshService.refresh(
                        OLD_REFRESH_TOKEN
                );

        assertEquals(
                NOW.plus(Duration.ofDays(7)),
                result.refreshToken().expiresAt()
        );
    }

    @Test
    void shouldValidateTokenBeforeRotation() {

        prepareSuccessfulRefresh(Role.ADMIN);

        tokenRefreshService.refresh(
                OLD_REFRESH_TOKEN
        );

        InOrder order =
                inOrder(refreshTokenService);

        order.verify(refreshTokenService)
                .validateAndGetUserId(
                        OLD_REFRESH_TOKEN
                );

        order.verify(refreshTokenService)
                .rotateToken(
                        OLD_REFRESH_TOKEN
                );
    }

    @Test
    void shouldRotateTokenBeforeGeneratingJwt() {

        prepareSuccessfulRefresh(Role.ADMIN);

        tokenRefreshService.refresh(
                OLD_REFRESH_TOKEN
        );

        InOrder order = inOrder(
                refreshTokenService,
                userRepository,
                jwtService
        );

        order.verify(refreshTokenService)
                .validateAndGetUserId(
                        OLD_REFRESH_TOKEN
                );

        order.verify(refreshTokenService)
                .rotateToken(
                        OLD_REFRESH_TOKEN
                );

        order.verify(userRepository)
                .findByIdForUpdate(USER_ID);

        order.verify(jwtService)
                .generateAccessToken(
                        any(CustomUserDetails.class)
                );
    }

    @Test
    void shouldGenerateTokenForCorrectUser() {

        prepareSuccessfulRefresh(Role.ADMIN);

        tokenRefreshService.refresh(
                OLD_REFRESH_TOKEN
        );

        ArgumentCaptor<CustomUserDetails> captor =
                ArgumentCaptor.forClass(
                        CustomUserDetails.class
                );

        verify(jwtService)
                .generateAccessToken(captor.capture());

        assertEquals(
                USER_ID,
                captor.getValue().getUserId()
        );

        assertTrue(
                captor.getValue().isEnabled()
        );
    }

    @Test
    void shouldPreserveAdminRole() {

        prepareSuccessfulRefresh(Role.ADMIN);

        tokenRefreshService.refresh(
                OLD_REFRESH_TOKEN
        );

        verify(jwtService)
                .generateAccessToken(
                        argThat(details ->
                                details.getRole() == Role.ADMIN
                        )
                );
    }

    @Test
    void shouldPreserveTrainerRole() {

        prepareSuccessfulRefresh(Role.TRAINER);

        tokenRefreshService.refresh(
                OLD_REFRESH_TOKEN
        );

        verify(jwtService)
                .generateAccessToken(
                        argThat(details ->
                                details.getRole() == Role.TRAINER
                        )
                );
    }

    @Test
    void shouldPreserveLearnerRole() {

        prepareSuccessfulRefresh(Role.LEARNER);

        tokenRefreshService.refresh(
                OLD_REFRESH_TOKEN
        );

        verify(jwtService)
                .generateAccessToken(
                        argThat(details ->
                                details.getRole() == Role.LEARNER
                        )
                );
    }

    @Test
    void shouldRejectNullRefreshToken() {

        when(refreshTokenService.validateAndGetUserId(null))
                .thenThrow(
                        new UnauthorizedException(
                                "Invalid or expired token"
                        )
                );

        assertThrows(
                UnauthorizedException.class,
                () -> tokenRefreshService.refresh(null)
        );

        verify(refreshTokenService, never())
                .rotateToken(
                        nullable(String.class)
                );

        verifyNoInteractions(
                userRepository,
                jwtService
        );
    }

    @Test
    void shouldRejectMalformedRefreshToken() {

        String invalidToken =
                "malformed-token";

        when(refreshTokenService.validateAndGetUserId(
                invalidToken
        )).thenThrow(
                new UnauthorizedException(
                        "Invalid or expired token"
                )
        );

        assertThrows(
                UnauthorizedException.class,
                () -> tokenRefreshService.refresh(
                        invalidToken
                )
        );

        verify(refreshTokenService, never())
                .rotateToken(anyString());

        verifyNoInteractions(
                userRepository,
                jwtService
        );
    }

    @Test
    void shouldRejectExpiredRefreshToken() {

        when(refreshTokenService.validateAndGetUserId(
                OLD_REFRESH_TOKEN
        )).thenThrow(
                new UnauthorizedException(
                        "Invalid or expired refresh token"
                )
        );

        assertThrows(
                UnauthorizedException.class,
                () -> tokenRefreshService.refresh(
                        OLD_REFRESH_TOKEN
                )
        );

        verify(refreshTokenService, never())
                .rotateToken(anyString());

        verifyNoInteractions(jwtService);
    }

    @Test
    void shouldRejectPreviouslyConsumedToken() {

        when(refreshTokenService.validateAndGetUserId(
                OLD_REFRESH_TOKEN
        )).thenReturn(USER_ID);

        when(refreshTokenService.rotateToken(
                OLD_REFRESH_TOKEN
        )).thenThrow(
                new UnauthorizedException(
                        "Invalid or expired refresh token"
                )
        );

        assertThrows(
                UnauthorizedException.class,
                () -> tokenRefreshService.refresh(
                        OLD_REFRESH_TOKEN
                )
        );

        verifyNoInteractions(
                userRepository,
                jwtService
        );
    }

    @Test
    void shouldRejectDeletedUser() {

        prepareSuccessfulRefresh(Role.ADMIN);

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.empty());

        UnauthorizedException exception =
                assertThrows(
                        UnauthorizedException.class,
                        () -> tokenRefreshService.refresh(
                                OLD_REFRESH_TOKEN
                        )
                );

        assertEquals(
                "Invalid or expired refresh token",
                exception.getMessage()
        );

        verifyNoInteractions(jwtService);
    }

    @Test
    void shouldRejectInactiveUser() {

        prepareSuccessfulRefresh(Role.LEARNER);

        when(user.isActive())
                .thenReturn(false);

        assertThrows(
                UnauthorizedException.class,
                () -> tokenRefreshService.refresh(
                        OLD_REFRESH_TOKEN
                )
        );

        verifyNoInteractions(jwtService);
    }

    @Test
    void shouldPropagateJwtGenerationFailure() {

        prepareSuccessfulRefresh(Role.ADMIN);

        when(jwtService.generateAccessToken(
                any(CustomUserDetails.class)
        )).thenThrow(
                new IllegalStateException(
                        "JWT generation failed"
                )
        );

        assertThrows(
                IllegalStateException.class,
                () -> tokenRefreshService.refresh(
                        OLD_REFRESH_TOKEN
                )
        );
    }

    @Test
    void shouldRotateTokenOnlyOncePerRequest() {

        prepareSuccessfulRefresh(Role.ADMIN);

        tokenRefreshService.refresh(
                OLD_REFRESH_TOKEN
        );

        verify(refreshTokenService, times(1))
                .rotateToken(OLD_REFRESH_TOKEN);

        verify(jwtService, times(1))
                .generateAccessToken(
                        any(CustomUserDetails.class)
                );
    }

    @Test
    void shouldProtectRefreshTokenInToString() {

        prepareSuccessfulRefresh(Role.ADMIN);

        RefreshResult result =
                tokenRefreshService.refresh(
                        OLD_REFRESH_TOKEN
                );

        assertFalse(
                result.toString()
                        .contains(NEW_REFRESH_TOKEN)
        );
    }

    @Test
    void shouldProtectAccessTokenInToString() {

        prepareSuccessfulRefresh(Role.ADMIN);

        RefreshResult result =
                tokenRefreshService.refresh(
                        OLD_REFRESH_TOKEN
                );

        assertFalse(
                result.toString()
                        .contains(NEW_ACCESS_TOKEN)
        );
    }
}