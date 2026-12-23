package com.calibo.attendance.auth.security;

import com.calibo.attendance.auth.service.CustomUserDetailsService;

import org.springframework.core.convert.converter.Converter;

import org.springframework.security.authentication.AbstractAuthenticationToken;

import org.springframework.security.core.userdetails.UsernameNotFoundException;

import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;

import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import org.springframework.stereotype.Component;

@Component
public class CustomJwtAuthenticationConverter
        implements Converter<
                Jwt,
                AbstractAuthenticationToken
        > {

    private final CustomUserDetailsService
            userDetailsService;

    public CustomJwtAuthenticationConverter(
            CustomUserDetailsService userDetailsService) {

        this.userDetailsService =
                userDetailsService;
    }

    @Override
    public AbstractAuthenticationToken convert(
            Jwt jwt) {

        Long userId;

        try {

            userId = Long.valueOf(
                    jwt.getSubject()
            );

        } catch (
                IllegalArgumentException
                | NullPointerException exception
        ) {

            throw invalidToken();
        }

        if (userId <= 0) {

            throw invalidToken();
        }

        CustomUserDetails userDetails;

        try {

            userDetails =
                    userDetailsService.loadUserById(
                            userId
                    );

        } catch (
                UsernameNotFoundException exception
        ) {

            throw invalidToken();
        }

        try {

            if (!userDetails.isEnabled()) {

                throw invalidToken();
            }

            String issuedRole =
                    jwt.getClaimAsString("role");

            if (!userDetails.getRole()
                    .name()
                    .equals(issuedRole)) {

                throw invalidToken();
            }

            Object version = jwt.getClaims().get("security_version");
            if (!(version instanceof Integer || version instanceof Long)
                    || ((Number) version).longValue() != userDetails.getSecurityVersion()) {
                throw invalidToken();
            }

            return new JwtAuthenticationToken(
                    jwt,
                    userDetails.getAuthorities(),
                    userId.toString()
            );

        } finally {

            userDetails.eraseCredentials();
        }
    }

    private OAuth2AuthenticationException invalidToken() {

        return new OAuth2AuthenticationException(
                new OAuth2Error(
                        "invalid_token",
                        "Invalid or expired access token",
                        null
                )
        );
    }
}
