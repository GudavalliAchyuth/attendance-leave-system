package com.calibo.attendance.auth.controller;

import com.calibo.attendance.auth.dto.AuthenticatedUserResponse;
import com.calibo.attendance.auth.dto.LoginRequest;
import com.calibo.attendance.auth.dto.LoginResponse;
import com.calibo.attendance.auth.dto.TokenResponse;

import com.calibo.attendance.auth.model.IssuedRefreshToken;
import com.calibo.attendance.auth.model.LoginResult;
import com.calibo.attendance.auth.model.RefreshResult;

import com.calibo.attendance.auth.service.AuthService;
import com.calibo.attendance.auth.service.TokenRefreshService;
import com.calibo.attendance.auth.service.TokenRevocationService;
import com.calibo.attendance.auth.service.RefreshCookieService;

import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.UnauthorizedException;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthControllerTest {

    private static final String RAW_TOKEN =
            "A".repeat(43);

    private static final String REPLACEMENT_TOKEN =
            "B" + "A".repeat(42);

    private static final String COOKIE_NAME =
            "attendance_refresh";

    private static final Instant NOW =
            Instant.parse("2026-12-15T10:00:00Z");

    private AuthService authService;

    private TokenRefreshService tokenRefreshService;

    private TokenRevocationService tokenRevocationService;

    private RefreshCookieService refreshCookieService;

    private AuthController authController;

    private HttpServletRequest request;

    private LoginRequest loginRequest;

    private LoginResult loginResult;

    private RefreshResult refreshResult;

    @BeforeEach
    void setUp() {

        authService = mock(AuthService.class);

        tokenRefreshService =
                mock(TokenRefreshService.class);

        tokenRevocationService =
                mock(TokenRevocationService.class);

        refreshCookieService =
                mock(RefreshCookieService.class);

        request = mock(HttpServletRequest.class);

        authController = new AuthController(
                authService,
                tokenRefreshService,
                tokenRevocationService,
                refreshCookieService
        );

        loginRequest = new LoginRequest(
                "attendance_user",
                "Attendance@2026"
        );

        AuthenticatedUserResponse user =
                new AuthenticatedUserResponse(
                        100L,
                        "attendance_user",
                        "attendance@example.com",
                        "Attendance User",
                        null,
                        Role.ADMIN,
                        true,
                        null,
                        null,
                        NOW
                );

        loginResult = new LoginResult(
                new LoginResponse(
                        "login-access-token",
                        "Bearer",
                        900L,
                        user
                ),
                new IssuedRefreshToken(
                        RAW_TOKEN,
                        NOW.plus(Duration.ofDays(7))
                )
        );

        refreshResult = new RefreshResult(
                new TokenResponse(
                        "replacement-access-token",
                        "Bearer",
                        900L
                ),
                new IssuedRefreshToken(
                        REPLACEMENT_TOKEN,
                        NOW.plus(Duration.ofDays(7))
                )
        );
    }

    private ResponseCookie createCookie(
            String value,
            Duration maxAge) {

        return ResponseCookie
                .from(COOKIE_NAME, value)
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path("/api/auth")
                .maxAge(maxAge)
                .build();
    }

    private void prepareLogin() {

        when(authService.login(loginRequest))
                .thenReturn(loginResult);

        when(refreshCookieService.createRefreshCookie(
                loginResult.refreshToken()
        )).thenReturn(
                createCookie(
                        RAW_TOKEN,
                        Duration.ofDays(7)
                )
        );
    }

    private void prepareRefresh() {

        when(refreshCookieService.extractRefreshToken(request))
                .thenReturn(Optional.of(RAW_TOKEN));

        when(tokenRefreshService.refresh(RAW_TOKEN))
                .thenReturn(refreshResult);

        when(refreshCookieService.createRefreshCookie(
                refreshResult.refreshToken()
        )).thenReturn(
                createCookie(
                        REPLACEMENT_TOKEN,
                        Duration.ofDays(7)
                )
        );
    }

    private void prepareLogout() {

        when(refreshCookieService.clearRefreshCookie())
                .thenReturn(
                        createCookie("", Duration.ZERO)
                );
    }

    @Test
    void shouldReturnSuccessfulLoginStatus() {

        prepareLogin();

        var response = authController.login(loginRequest);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );
    }

    @Test
    void shouldReturnSuccessfulLoginBody() {

        prepareLogin();

        var response = authController.login(loginRequest);

        assertNotNull(response.getBody());

        assertTrue(response.getBody().success());

        assertEquals(
                "Login successful",
                response.getBody().message()
        );
    }

    @Test
    void shouldReturnAccessTokenAfterLogin() {

        prepareLogin();

        var response = authController.login(loginRequest);

        assertEquals(
                "login-access-token",
                response.getBody().data().accessToken()
        );
    }

    @Test
    void shouldReturnAuthenticatedUser() {

        prepareLogin();

        var response = authController.login(loginRequest);

        assertEquals(
                100L,
                response.getBody().data().user().id()
        );

        assertEquals(
                Role.ADMIN,
                response.getBody().data().user().role()
        );
    }

    @Test
    void shouldReturnBearerTokenType() {

        prepareLogin();

        var response = authController.login(loginRequest);

        assertEquals(
                "Bearer",
                response.getBody().data().tokenType()
        );
    }

    @Test
    void shouldReturnAccessTokenLifetime() {

        prepareLogin();

        var response = authController.login(loginRequest);

        assertEquals(
                900L,
                response.getBody().data().expiresIn()
        );
    }

    @Test
    void shouldSetRefreshCookieAfterLogin() {

        prepareLogin();

        var response = authController.login(loginRequest);

        String cookie = response.getHeaders()
                .getFirst(HttpHeaders.SET_COOKIE);

        assertNotNull(cookie);

        assertTrue(
                cookie.contains(COOKIE_NAME + "=" + RAW_TOKEN)
        );

        assertTrue(cookie.contains("HttpOnly"));
    }

    @Test
    void shouldPreventLoginResponseCaching() {

        prepareLogin();

        assertNoCache(
                authController.login(loginRequest)
        );
    }

    @Test
    void shouldDelegateLoginToAuthenticationService() {

        prepareLogin();

        authController.login(loginRequest);

        verify(authService).login(loginRequest);

        verify(refreshCookieService)
                .createRefreshCookie(
                        loginResult.refreshToken()
                );
    }

    @Test
    void shouldPropagateInvalidLoginException() {

        when(authService.login(loginRequest))
                .thenThrow(
                        new UnauthorizedException(
                                "Invalid username or password"
                        )
                );

        assertThrows(
                UnauthorizedException.class,
                () -> authController.login(loginRequest)
        );

        verifyNoInteractions(refreshCookieService);
    }

    @Test
    void shouldReturnSuccessfulRefreshStatus() {

        prepareRefresh();

        var response = authController.refresh(request);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertTrue(response.getBody().success());
    }

    @Test
    void shouldReturnRefreshSuccessMessage() {

        prepareRefresh();

        var response = authController.refresh(request);

        assertEquals(
                "Token refreshed successfully",
                response.getBody().message()
        );
    }

    @Test
    void shouldReturnReplacementAccessToken() {

        prepareRefresh();

        var response = authController.refresh(request);

        assertEquals(
                "replacement-access-token",
                response.getBody().data().accessToken()
        );
    }

    @Test
    void shouldSetReplacementRefreshCookie() {

        prepareRefresh();

        var response = authController.refresh(request);

        String cookie = response.getHeaders()
                .getFirst(HttpHeaders.SET_COOKIE);

        assertNotNull(cookie);

        assertTrue(
                cookie.contains(
                        COOKIE_NAME + "=" + REPLACEMENT_TOKEN
                )
        );

        assertFalse(
                cookie.contains(
                        COOKIE_NAME + "=" + RAW_TOKEN
                )
        );
    }

    @Test
    void shouldPreventRefreshResponseCaching() {

        prepareRefresh();

        assertNoCache(
                authController.refresh(request)
        );
    }

    @Test
    void shouldRejectMissingRefreshCookie() {

        when(refreshCookieService.extractRefreshToken(request))
                .thenReturn(Optional.empty());

        UnauthorizedException exception =
                assertThrows(
                        UnauthorizedException.class,
                        () -> authController.refresh(request)
                );

        assertEquals(
                "Invalid or expired refresh token",
                exception.getMessage()
        );

        verifyNoInteractions(tokenRefreshService);
    }

    @Test
    void shouldPropagateInvalidRefreshTokenException() {

        when(refreshCookieService.extractRefreshToken(request))
                .thenReturn(Optional.of(RAW_TOKEN));

        when(tokenRefreshService.refresh(RAW_TOKEN))
                .thenThrow(
                        new UnauthorizedException(
                                "Invalid or expired refresh token"
                        )
                );

        assertThrows(
                UnauthorizedException.class,
                () -> authController.refresh(request)
        );

        verify(refreshCookieService, never())
                .createRefreshCookie(any());
    }

    @Test
    void shouldDelegateRefreshToTokenService() {

        prepareRefresh();

        authController.refresh(request);

        verify(tokenRefreshService)
                .refresh(RAW_TOKEN);

        verify(refreshCookieService)
                .createRefreshCookie(
                        refreshResult.refreshToken()
                );
    }

    @Test
    void shouldLogoutSuccessfully() {

        prepareLogout();

        when(refreshCookieService.extractRefreshToken(request))
                .thenReturn(Optional.of(RAW_TOKEN));

        var response = authController.logout(request);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertTrue(response.getBody().success());

        assertEquals(
                "Logout successful",
                response.getBody().message()
        );
    }

    @Test
    void shouldRevokeRefreshTokenDuringLogout() {

        prepareLogout();

        when(refreshCookieService.extractRefreshToken(request))
                .thenReturn(Optional.of(RAW_TOKEN));

        authController.logout(request);

        verify(tokenRevocationService)
                .revokeRefreshToken(RAW_TOKEN);
    }

    @Test
    void shouldAllowLogoutWithoutRefreshCookie() {

        prepareLogout();

        when(refreshCookieService.extractRefreshToken(request))
                .thenReturn(Optional.empty());

        var response = authController.logout(request);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        verifyNoInteractions(tokenRevocationService);
    }

    @Test
    void shouldClearRefreshCookieDuringLogout() {

        prepareLogout();

        when(refreshCookieService.extractRefreshToken(request))
                .thenReturn(Optional.of(RAW_TOKEN));

        var response = authController.logout(request);

        String cookie = response.getHeaders()
                .getFirst(HttpHeaders.SET_COOKIE);

        assertNotNull(cookie);

        assertTrue(cookie.contains("Max-Age=0"));

        assertTrue(cookie.contains("Path=/api/auth"));

        assertTrue(cookie.contains("HttpOnly"));
    }

    @Test
    void shouldReturnNullDataAfterLogout() {

        prepareLogout();

        when(refreshCookieService.extractRefreshToken(request))
                .thenReturn(Optional.empty());

        var response = authController.logout(request);

        assertNull(response.getBody().data());
    }

    @Test
    void shouldPreventLogoutResponseCaching() {

        prepareLogout();

        when(refreshCookieService.extractRefreshToken(request))
                .thenReturn(Optional.empty());

        assertNoCache(
                authController.logout(request)
        );
    }

    @Test
    void shouldClearCookieEvenWhenTokenIsMissing() {

        prepareLogout();

        when(refreshCookieService.extractRefreshToken(request))
                .thenReturn(Optional.empty());

        authController.logout(request);

        verify(refreshCookieService)
                .clearRefreshCookie();
    }

    private void assertNoCache(
            ResponseEntity<?> response) {

        assertEquals(
                "no-store",
                response.getHeaders()
                        .getFirst(HttpHeaders.CACHE_CONTROL)
        );

        assertEquals(
                "no-cache",
                response.getHeaders()
                        .getFirst(HttpHeaders.PRAGMA)
        );
    }
}