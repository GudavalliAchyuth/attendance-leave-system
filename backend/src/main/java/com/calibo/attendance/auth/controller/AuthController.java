package com.calibo.attendance.auth.controller;

import com.calibo.attendance.auth.dto.LoginRequest;
import com.calibo.attendance.auth.dto.LoginResponse;
import com.calibo.attendance.auth.dto.TokenResponse;

import com.calibo.attendance.auth.model.LoginResult;
import com.calibo.attendance.auth.model.RefreshResult;

import com.calibo.attendance.auth.service.AuthService;
import com.calibo.attendance.auth.service.RefreshCookieService;
import com.calibo.attendance.auth.service.TokenRefreshService;
import com.calibo.attendance.auth.service.TokenRevocationService;

import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.common.exception.UnauthorizedException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(
        value = "/api/auth",
        produces = MediaType.APPLICATION_JSON_VALUE
)
public class AuthController {

    @org.springframework.web.bind.annotation.ExceptionHandler(
            com.calibo.attendance.auth.service.FirstLogin.Required.class)
    public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> initialChange(
            com.calibo.attendance.auth.service.FirstLogin.Required problem) {
        java.util.Map<String, Object> data = java.util.Map.of(
                "code", "PASSWORD_CHANGE_REQUIRED",
                "activationCodeRequired", problem.codeRequired);
        return ResponseEntity.status(409).cacheControl(CacheControl.noStore())
                .body(new ApiResponse<>(false, "Choose a personal password.", data,
                        java.time.Instant.now()));
    }

    private final AuthService authService;

    private final TokenRefreshService tokenRefreshService;

    private final TokenRevocationService
            tokenRevocationService;

    private final RefreshCookieService refreshCookieService;

    public AuthController(
            AuthService authService,
            TokenRefreshService tokenRefreshService,
            TokenRevocationService tokenRevocationService,
            RefreshCookieService refreshCookieService) {

        this.authService =
                authService;

        this.tokenRefreshService =
                tokenRefreshService;

        this.tokenRevocationService =
                tokenRevocationService;

        this.refreshCookieService =
                refreshCookieService;
    }

    /**
     * Authenticates a user and issues access
     * and refresh tokens.
     */
    @PostMapping(
            value = "/login",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request) {

        LoginResult result =
                authService.login(request);

        ResponseCookie refreshCookie =
                refreshCookieService.createRefreshCookie(
                        result.refreshToken()
                );

        return ResponseEntity.ok()

                .header(
                        HttpHeaders.SET_COOKIE,
                        refreshCookie.toString()
                )

                .cacheControl(
                        CacheControl.noStore()
                )

                .header(
                        HttpHeaders.PRAGMA,
                        "no-cache"
                )

                .body(
                        ApiResponse.success(
                                "Login successful",
                                result.response()
                        )
                );
    }

    /**
     * Rotates the refresh token and issues
     * a replacement access token.
     */
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<TokenResponse>> refresh(
            HttpServletRequest request) {

        String rawRefreshToken =
                refreshCookieService
                        .extractRefreshToken(request)
                        .orElseThrow(
                                () -> new UnauthorizedException(
                                        "Invalid or expired refresh token"
                                )
                        );

        RefreshResult result =
                tokenRefreshService.refresh(
                        rawRefreshToken
                );

        ResponseCookie replacementCookie =
                refreshCookieService.createRefreshCookie(
                        result.refreshToken()
                );

        return ResponseEntity.ok()

                .header(
                        HttpHeaders.SET_COOKIE,
                        replacementCookie.toString()
                )

                .cacheControl(
                        CacheControl.noStore()
                )

                .header(
                        HttpHeaders.PRAGMA,
                        "no-cache"
                )

                .body(
                        ApiResponse.success(
                                "Token refreshed successfully",
                                result.response()
                        )
                );
    }

    /**
     * Revokes the current refresh token
     * and clears the browser cookie.
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            HttpServletRequest request) {

        refreshCookieService
                .extractRefreshToken(request)
                .ifPresent(
                        tokenRevocationService
                                ::revokeRefreshToken
                );

        ResponseCookie expiredCookie =
                refreshCookieService.clearRefreshCookie();

        return ResponseEntity.ok()

                .header(
                        HttpHeaders.SET_COOKIE,
                        expiredCookie.toString()
                )

                .cacheControl(
                        CacheControl.noStore()
                )

                .header(
                        HttpHeaders.PRAGMA,
                        "no-cache"
                )

                .body(
                        ApiResponse.<Void>success(
                                "Logout successful",
                                null
                        )
                );
    }
}