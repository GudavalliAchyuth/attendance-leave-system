package com.calibo.attendance.auth.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;

import org.springframework.security.web.AuthenticationEntryPoint;

import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class CustomAuthenticationEntryPoint
        implements AuthenticationEntryPoint {

    private final SecurityErrorResponseWriter
            errorResponseWriter;

    public CustomAuthenticationEntryPoint(
            SecurityErrorResponseWriter errorResponseWriter) {

        this.errorResponseWriter =
                errorResponseWriter;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception)
            throws IOException {

        if (response.isCommitted()) {

            return;
        }

        String message =
                "Authentication is required";

        String authenticateHeader =
                "Bearer";

        if (exception instanceof
                OAuth2AuthenticationException oauthException) {

            String errorCode =
                    oauthException
                            .getError()
                            .getErrorCode();

            if ("invalid_token".equals(errorCode)) {

                message =
                        "Invalid or expired access token";

                authenticateHeader =
                        "Bearer error=\"invalid_token\"";
            }
        }

        response.setHeader(
                HttpHeaders.WWW_AUTHENTICATE,
                authenticateHeader
        );

        errorResponseWriter.write(
                request,
                response,
                HttpStatus.UNAUTHORIZED,
                message
        );
    }
}