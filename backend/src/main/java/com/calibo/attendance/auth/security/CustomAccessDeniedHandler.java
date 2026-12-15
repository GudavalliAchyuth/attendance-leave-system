package com.calibo.attendance.auth.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;

import org.springframework.security.access.AccessDeniedException;

import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;

import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class CustomAccessDeniedHandler
        implements AccessDeniedHandler {

    private final SecurityErrorResponseWriter
            errorResponseWriter;

    public CustomAccessDeniedHandler(
            SecurityErrorResponseWriter errorResponseWriter) {

        this.errorResponseWriter =
                errorResponseWriter;
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException exception)
            throws IOException {

        String message =
                "You do not have permission to perform this operation";

        if (exception instanceof CsrfException) {

            message =
                    "Missing or invalid CSRF token";
        }

        errorResponseWriter.write(
                request,
                response,
                HttpStatus.FORBIDDEN,
                message
        );
    }
}