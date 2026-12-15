package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.config.AuthProperties;
import com.calibo.attendance.auth.model.IssuedRefreshToken;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

@Service
public class RefreshCookieService {

    private static final String COOKIE_PATH =
            "/api/auth";

    private final AuthProperties authProperties;

    private final Clock clock;

    public RefreshCookieService(
            AuthProperties authProperties,
            Clock clock) {

        this.authProperties =
                authProperties;

        this.clock =
                clock;
    }

    /**
     * Creates a browser cookie containing
     * the issued refresh token.
     */
    public ResponseCookie createRefreshCookie(
            IssuedRefreshToken refreshToken) {

        Objects.requireNonNull(
                refreshToken,
                "Refresh token is required"
        );

        Duration remainingLifetime =
                Duration.between(
                        clock.instant(),
                        refreshToken.expiresAt()
                );

        if (remainingLifetime.isNegative()
                || remainingLifetime.isZero()) {

            throw new IllegalStateException(
                    "Cannot create an expired refresh cookie"
            );
        }

        return buildCookie(
                refreshToken.rawToken(),
                remainingLifetime
        );
    }

    /**
     * Creates an expired cookie to remove
     * the existing browser refresh token.
     */
    public ResponseCookie clearRefreshCookie() {

        return buildCookie(
                "",
                Duration.ZERO
        );
    }

    /**
     * Extracts the refresh token from the
     * incoming HTTP request.
     *
     * Duplicate cookies are rejected to avoid
     * ambiguous token selection.
     */
    public Optional<String> extractRefreshToken(
            HttpServletRequest request) {

        Objects.requireNonNull(
                request,
                "HTTP request is required"
        );

        Cookie[] cookies = request.getCookies();

        if (cookies == null) {

            return Optional.empty();
        }

        String token = null;

        int matchingCookies = 0;

        for (Cookie cookie : cookies) {

            if (!authProperties
                    .refreshCookieName()
                    .equals(cookie.getName())) {

                continue;
            }

            matchingCookies++;

            if (matchingCookies > 1) {

                return Optional.empty();
            }

            token = cookie.getValue();
        }

        if (token == null || token.isBlank()) {

            return Optional.empty();
        }

        return Optional.of(token);
    }

    /**
     * Centralized cookie construction.
     */
    private ResponseCookie buildCookie(
            String value,
            Duration maxAge) {

        return ResponseCookie
                .from(
                        authProperties.refreshCookieName(),
                        value
                )

                .httpOnly(true)

                .secure(
                        authProperties.cookieSecure()
                )

                .sameSite(
                        authProperties.cookieSameSite()
                )

                .path(COOKIE_PATH)

                .maxAge(maxAge)

                .build();
    }
}