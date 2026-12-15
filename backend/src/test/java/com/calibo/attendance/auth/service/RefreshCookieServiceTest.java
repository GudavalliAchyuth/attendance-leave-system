package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.config.AuthProperties;
import com.calibo.attendance.auth.model.IssuedRefreshToken;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.ResponseCookie;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RefreshCookieServiceTest {

    private static final String COOKIE_NAME =
            "attendance_refresh";

    private static final String RAW_TOKEN =
            "A".repeat(43);

    private static final Instant NOW =
            Instant.parse("2026-12-15T10:00:00Z");

    private static final Duration EXPIRATION =
            Duration.ofDays(7);

    private RefreshCookieService cookieService;

    private Clock clock;

    @BeforeEach
    void setUp() {

        clock = Clock.fixed(
                NOW,
                ZoneOffset.UTC
        );

        cookieService = createService(
                COOKIE_NAME,
                false,
                "Strict"
        );
    }

    private RefreshCookieService createService(
            String cookieName,
            boolean secure,
            String sameSite) {

        AuthProperties properties =
                new AuthProperties(
                        12,
                        EXPIRATION,
                        cookieName,
                        secure,
                        sameSite,
                        List.of("http://localhost:5173")
                );

        return new RefreshCookieService(
                properties,
                clock
        );
    }

    private IssuedRefreshToken validToken() {

        return new IssuedRefreshToken(
                RAW_TOKEN,
                NOW.plus(EXPIRATION)
        );
    }

    private HttpServletRequest createRequest(
            Cookie... cookies) {

        HttpServletRequest request =
                mock(HttpServletRequest.class);

        when(request.getCookies())
                .thenReturn(cookies);

        return request;
    }

    @Test
    void shouldCreateRefreshCookie() {

        ResponseCookie cookie =
                cookieService.createRefreshCookie(
                        validToken()
                );

        assertNotNull(cookie);
    }

    @Test
    void shouldUseConfiguredCookieName() {

        ResponseCookie cookie =
                cookieService.createRefreshCookie(
                        validToken()
                );

        assertEquals(
                COOKIE_NAME,
                cookie.getName()
        );
    }

    @Test
    void shouldStoreRawRefreshTokenInCookie() {

        ResponseCookie cookie =
                cookieService.createRefreshCookie(
                        validToken()
                );

        assertEquals(
                RAW_TOKEN,
                cookie.getValue()
        );
    }

    @Test
    void shouldSetHttpOnlyAttribute() {

        ResponseCookie cookie =
                cookieService.createRefreshCookie(
                        validToken()
                );

        assertTrue(
                cookie.isHttpOnly()
        );
    }

    @Test
    void shouldDisableSecureAttributeForLocalDevelopment() {

        ResponseCookie cookie =
                cookieService.createRefreshCookie(
                        validToken()
                );

        assertFalse(
                cookie.isSecure()
        );
    }

    @Test
    void shouldEnableSecureAttributeForProduction() {

        RefreshCookieService productionService =
                createService(
                        COOKIE_NAME,
                        true,
                        "Strict"
                );

        ResponseCookie cookie =
                productionService.createRefreshCookie(
                        validToken()
                );

        assertTrue(
                cookie.isSecure()
        );
    }

    @Test
    void shouldUseStrictSameSitePolicy() {

        ResponseCookie cookie =
                cookieService.createRefreshCookie(
                        validToken()
                );

        assertEquals(
                "Strict",
                cookie.getSameSite()
        );
    }

    @Test
    void shouldSupportConfiguredLaxSameSitePolicy() {

        RefreshCookieService laxService =
                createService(
                        COOKIE_NAME,
                        true,
                        "Lax"
                );

        ResponseCookie cookie =
                laxService.createRefreshCookie(
                        validToken()
                );

        assertEquals(
                "Lax",
                cookie.getSameSite()
        );
    }

    @Test
    void shouldSupportSecureSameSiteNonePolicy() {

        RefreshCookieService crossSiteService =
                createService(
                        COOKIE_NAME,
                        true,
                        "None"
                );

        ResponseCookie cookie =
                crossSiteService.createRefreshCookie(
                        validToken()
                );

        assertEquals(
                "None",
                cookie.getSameSite()
        );

        assertTrue(
                cookie.isSecure()
        );
    }

    @Test
    void shouldRestrictCookieToAuthenticationPath() {

        ResponseCookie cookie =
                cookieService.createRefreshCookie(
                        validToken()
                );

        assertEquals(
                "/api/auth",
                cookie.getPath()
        );
    }

    @Test
    void shouldCreateHostOnlyCookie() {

        ResponseCookie cookie =
                cookieService.createRefreshCookie(
                        validToken()
                );

        assertTrue(
                cookie.getDomain() == null
                        || cookie.getDomain().isBlank()
        );
    }

    @Test
    void shouldSetCorrectCookieMaxAge() {

        ResponseCookie cookie =
                cookieService.createRefreshCookie(
                        validToken()
                );

        assertEquals(
                EXPIRATION,
                cookie.getMaxAge()
        );

        assertEquals(
                604800L,
                cookie.getMaxAge().getSeconds()
        );
    }

    @Test
    void shouldUseRemainingTokenLifetime() {

        IssuedRefreshToken token =
                new IssuedRefreshToken(
                        RAW_TOKEN,
                        NOW.plus(Duration.ofHours(2))
                );

        ResponseCookie cookie =
                cookieService.createRefreshCookie(
                        token
                );

        assertEquals(
                Duration.ofHours(2),
                cookie.getMaxAge()
        );
    }

    @Test
    void shouldRejectExpiredRefreshToken() {

        IssuedRefreshToken token =
                new IssuedRefreshToken(
                        RAW_TOKEN,
                        NOW.minusSeconds(1)
                );

        assertThrows(
                IllegalStateException.class,
                () -> cookieService.createRefreshCookie(
                        token
                )
        );
    }

    @Test
    void shouldRejectTokenExpiringAtCurrentTime() {

        IssuedRefreshToken token =
                new IssuedRefreshToken(
                        RAW_TOKEN,
                        NOW
                );

        assertThrows(
                IllegalStateException.class,
                () -> cookieService.createRefreshCookie(
                        token
                )
        );
    }

    @Test
    void shouldRejectNullIssuedToken() {

        assertThrows(
                NullPointerException.class,
                () -> cookieService.createRefreshCookie(
                        null
                )
        );
    }

    @Test
    void shouldCreateCookieClearingResponse() {

        ResponseCookie cookie =
                cookieService.clearRefreshCookie();

        assertNotNull(cookie);

        assertEquals(
                COOKIE_NAME,
                cookie.getName()
        );

        assertEquals(
                "",
                cookie.getValue()
        );
    }

    @Test
    void shouldSetZeroMaxAgeForClearedCookie() {

        ResponseCookie cookie =
                cookieService.clearRefreshCookie();

        assertEquals(
                Duration.ZERO,
                cookie.getMaxAge()
        );
    }

    @Test
    void shouldPreservePathWhenClearingCookie() {

        ResponseCookie original =
                cookieService.createRefreshCookie(
                        validToken()
                );

        ResponseCookie cleared =
                cookieService.clearRefreshCookie();

        assertEquals(
                original.getPath(),
                cleared.getPath()
        );

        assertEquals(
                original.getName(),
                cleared.getName()
        );

        assertEquals(
                original.getDomain(),
                cleared.getDomain()
        );
    }

    @Test
    void shouldPreserveSecurityAttributesWhenClearingCookie() {

        RefreshCookieService productionService =
                createService(
                        COOKIE_NAME,
                        true,
                        "Strict"
                );

        ResponseCookie cookie =
                productionService.clearRefreshCookie();

        assertTrue(
                cookie.isHttpOnly()
        );

        assertTrue(
                cookie.isSecure()
        );

        assertEquals(
                "Strict",
                cookie.getSameSite()
        );
    }

    @Test
    void shouldExtractValidRefreshCookie() {

        HttpServletRequest request =
                createRequest(
                        new Cookie(
                                COOKIE_NAME,
                                RAW_TOKEN
                        )
                );

        Optional<String> result =
                cookieService.extractRefreshToken(
                        request
                );

        assertTrue(
                result.isPresent()
        );

        assertEquals(
                RAW_TOKEN,
                result.orElseThrow()
        );
    }

    @Test
    void shouldReturnEmptyWhenCookiesAreNull() {

        HttpServletRequest request =
                mock(HttpServletRequest.class);

        when(request.getCookies())
                .thenReturn(null);

        assertTrue(
                cookieService
                        .extractRefreshToken(request)
                        .isEmpty()
        );
    }

    @Test
    void shouldReturnEmptyWhenCookieArrayIsEmpty() {

        HttpServletRequest request =
                createRequest();

        assertTrue(
                cookieService
                        .extractRefreshToken(request)
                        .isEmpty()
        );
    }

    @Test
    void shouldIgnoreUnrelatedCookies() {

        HttpServletRequest request =
                createRequest(
                        new Cookie(
                                "unrelated_cookie",
                                "unrelated_value"
                        )
                );

        assertTrue(
                cookieService
                        .extractRefreshToken(request)
                        .isEmpty()
        );
    }

    @Test
    void shouldFindRefreshCookieAmongOtherCookies() {

        HttpServletRequest request =
                createRequest(

                        new Cookie(
                                "theme",
                                "dark"
                        ),

                        new Cookie(
                                COOKIE_NAME,
                                RAW_TOKEN
                        ),

                        new Cookie(
                                "language",
                                "en"
                        )
                );

        assertEquals(
                RAW_TOKEN,
                cookieService
                        .extractRefreshToken(request)
                        .orElseThrow()
        );
    }

    @Test
    void shouldRejectDuplicateRefreshCookies() {

        HttpServletRequest request =
                createRequest(

                        new Cookie(
                                COOKIE_NAME,
                                RAW_TOKEN
                        ),

                        new Cookie(
                                COOKIE_NAME,
                                "B" + "A".repeat(42)
                        )
                );

        assertTrue(
                cookieService
                        .extractRefreshToken(request)
                        .isEmpty()
        );
    }

    @Test
    void shouldRejectDuplicateCookiesWithIdenticalValues() {

        HttpServletRequest request =
                createRequest(

                        new Cookie(
                                COOKIE_NAME,
                                RAW_TOKEN
                        ),

                        new Cookie(
                                COOKIE_NAME,
                                RAW_TOKEN
                        )
                );

        assertTrue(
                cookieService
                        .extractRefreshToken(request)
                        .isEmpty()
        );
    }

    @Test
    void shouldRejectEmptyRefreshCookie() {

        HttpServletRequest request =
                createRequest(
                        new Cookie(
                                COOKIE_NAME,
                                ""
                        )
                );

        assertTrue(
                cookieService
                        .extractRefreshToken(request)
                        .isEmpty()
        );
    }

    @Test
    void shouldRejectBlankRefreshCookie() {

        HttpServletRequest request =
                createRequest(
                        new Cookie(
                                COOKIE_NAME,
                                "   "
                        )
                );

        assertTrue(
                cookieService
                        .extractRefreshToken(request)
                        .isEmpty()
        );
    }

    @Test
    void shouldRejectNullCookieValue() {

        Cookie cookie =
                mock(Cookie.class);

        when(cookie.getName())
                .thenReturn(COOKIE_NAME);

        when(cookie.getValue())
                .thenReturn(null);

        HttpServletRequest request =
                createRequest(cookie);

        assertTrue(
                cookieService
                        .extractRefreshToken(request)
                        .isEmpty()
        );
    }

    @Test
    void shouldRejectNullHttpRequest() {

        assertThrows(
                NullPointerException.class,
                () -> cookieService.extractRefreshToken(
                        null
                )
        );
    }

    @Test
    void shouldUseCustomConfiguredCookieName() {

        RefreshCookieService customService =
                createService(
                        "custom_refresh",
                        true,
                        "Strict"
                );

        ResponseCookie cookie =
                customService.createRefreshCookie(
                        validToken()
                );

        assertEquals(
                "custom_refresh",
                cookie.getName()
        );

        HttpServletRequest request =
                createRequest(
                        new Cookie(
                                "custom_refresh",
                                RAW_TOKEN
                        )
                );

        assertEquals(
                RAW_TOKEN,
                customService
                        .extractRefreshToken(request)
                        .orElseThrow()
        );
    }

    @Test
    void shouldIgnoreCookieWithDifferentLetterCase() {

        HttpServletRequest request =
                createRequest(
                        new Cookie(
                                "ATTENDANCE_REFRESH",
                                RAW_TOKEN
                        )
                );

        assertTrue(
                cookieService
                        .extractRefreshToken(request)
                        .isEmpty()
        );
    }

    @Test
    void shouldGenerateCorrectSetCookieHeader() {

        RefreshCookieService productionService =
                createService(
                        COOKIE_NAME,
                        true,
                        "Strict"
                );

        String header =
                productionService
                        .createRefreshCookie(validToken())
                        .toString();

        assertTrue(
                header.contains(
                        COOKIE_NAME + "=" + RAW_TOKEN
                )
        );

        assertTrue(
                header.contains("HttpOnly")
        );

        assertTrue(
                header.contains("Secure")
        );

        assertTrue(
                header.contains("SameSite=Strict")
        );

        assertTrue(
                header.contains("Path=/api/auth")
        );

        assertTrue(
                header.contains("Max-Age=604800")
        );
    }

    @Test
    void shouldGenerateCookieDeletionHeader() {

        String header =
                cookieService
                        .clearRefreshCookie()
                        .toString();

        assertTrue(
                header.contains("Max-Age=0")
        );

        assertTrue(
                header.contains("Path=/api/auth")
        );

        assertTrue(
                header.contains("HttpOnly")
        );
    }

    @Test
    void shouldDelegateNonBlankTokenValidationToTokenService() {

        String malformedToken =
                "invalid-token-format";

        HttpServletRequest request =
                createRequest(
                        new Cookie(
                                COOKIE_NAME,
                                malformedToken
                        )
                );

        assertEquals(
                malformedToken,
                cookieService
                        .extractRefreshToken(request)
                        .orElseThrow()
        );
    }
}