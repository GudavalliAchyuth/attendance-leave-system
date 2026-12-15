package com.calibo.attendance.auth.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestHandler;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;

@Configuration(proxyBeanMethods = false)
public class CsrfConfiguration {

    public static final String CSRF_COOKIE_NAME =
            "attendance_csrf";

    public static final String CSRF_HEADER_NAME =
            "X-XSRF-TOKEN";

    @Bean
    public CsrfTokenRepository csrfTokenRepository(
            AuthProperties authProperties) {

        CookieCsrfTokenRepository repository =
                new CookieCsrfTokenRepository();

        repository.setCookieName(
                CSRF_COOKIE_NAME
        );

        repository.setHeaderName(
                CSRF_HEADER_NAME
        );

        repository.setCookiePath(
                "/api/auth"
        );

        repository.setCookieCustomizer(
                cookie -> cookie

                        .httpOnly(true)

                        .secure(
                                authProperties.cookieSecure()
                        )

                        .sameSite(
                                authProperties.cookieSameSite()
                        )

                        .path("/api/auth")
        );

        return repository;
    }

    @Bean
    public CsrfTokenRequestHandler csrfTokenRequestHandler() {

        return new XorCsrfTokenRequestAttributeHandler();
    }
}