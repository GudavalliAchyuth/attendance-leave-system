package com.calibo.attendance.auth.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import org.springframework.security.access.AccessDeniedException;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InsufficientAuthenticationException;

import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;

import org.springframework.security.web.csrf.InvalidCsrfTokenException;
import org.springframework.security.web.csrf.MissingCsrfTokenException;
import org.springframework.security.web.csrf.DefaultCsrfToken;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;

class SecurityErrorHandlerTest {

    private ObjectMapper objectMapper;

    private SecurityErrorResponseWriter responseWriter;

    private CustomAuthenticationEntryPoint authenticationEntryPoint;

    private CustomAccessDeniedHandler accessDeniedHandler;

    private MockHttpServletRequest request;

    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {

        objectMapper = new ObjectMapper();

        responseWriter =
                new SecurityErrorResponseWriter(
                        objectMapper
                );

        authenticationEntryPoint =
                new CustomAuthenticationEntryPoint(
                        responseWriter
                );

        accessDeniedHandler =
                new CustomAccessDeniedHandler(
                        responseWriter
                );

        request = new MockHttpServletRequest();

        request.setRequestURI("/api/users");

        response = new MockHttpServletResponse();
    }

    private void unauthorized() throws Exception {

        authenticationEntryPoint.commence(
                request,
                response,
                new InsufficientAuthenticationException(
                        "Authentication required"
                )
        );
    }

    private void forbidden() throws Exception {

        accessDeniedHandler.handle(
                request,
                response,
                new AccessDeniedException(
                        "Access denied"
                )
        );
    }

    private JsonNode readBody() throws Exception {

        return objectMapper.readTree(
                response.getContentAsString()
        );
    }

    @Test
    void shouldReturnUnauthorizedStatus() throws Exception {

        unauthorized();

        assertEquals(
                401,
                response.getStatus()
        );
    }

    @Test
    void shouldReturnUnauthorizedJsonBody() throws Exception {

        unauthorized();

        JsonNode body = readBody();

        assertFalse(
                body.get("success").booleanValue()
        );

        assertEquals(
                401,
                body.get("status").intValue()
        );

        assertEquals(
                "Unauthorized",
                body.get("error").stringValue()
        );
    }

    @Test
    void shouldReturnGenericUnauthorizedMessage()
            throws Exception {

        unauthorized();

        assertEquals(
                "Authentication is required",
                readBody().get("message").stringValue()
        );
    }

    @Test
    void shouldReturnBearerAuthenticationHeader()
            throws Exception {

        unauthorized();

        assertEquals(
                "Bearer",
                response.getHeader(
                        HttpHeaders.WWW_AUTHENTICATE
                )
        );
    }

    @Test
    void shouldReturnInvalidTokenStatus()
            throws Exception {

        authenticationEntryPoint.commence(
                request,
                response,
                new OAuth2AuthenticationException(
                        new OAuth2Error(
                                "invalid_token",
                                "Internal token validation details",
                                null
                        )
                )
        );

        assertEquals(
                401,
                response.getStatus()
        );

        assertEquals(
                "Invalid or expired access token",
                readBody().get("message").stringValue()
        );
    }

    @Test
    void shouldReturnInvalidTokenBearerHeader()
            throws Exception {

        authenticationEntryPoint.commence(
                request,
                response,
                new OAuth2AuthenticationException(
                        new OAuth2Error("invalid_token")
                )
        );

        assertEquals(
                "Bearer error=\"invalid_token\"",
                response.getHeader(
                        HttpHeaders.WWW_AUTHENTICATE
                )
        );
    }

    @Test
    void shouldNotExposeAuthenticationExceptionDetails()
            throws Exception {

        authenticationEntryPoint.commence(
                request,
                response,
                new BadCredentialsException(
                        "sensitive-password-details"
                )
        );

        assertFalse(
                response.getContentAsString()
                        .contains(
                                "sensitive-password-details"
                        )
        );
    }

    @Test
    void shouldNotExposeJwtValidationDetails()
            throws Exception {

        authenticationEntryPoint.commence(
                request,
                response,
                new OAuth2AuthenticationException(
                        new OAuth2Error(
                                "invalid_token",
                                "sensitive-signature-details",
                                null
                        )
                )
        );

        assertFalse(
                response.getContentAsString()
                        .contains(
                                "sensitive-signature-details"
                        )
        );
    }

    @Test
    void shouldReturnForbiddenStatus()
            throws Exception {

        forbidden();

        assertEquals(
                403,
                response.getStatus()
        );
    }

    @Test
    void shouldReturnForbiddenJsonBody()
            throws Exception {

        forbidden();

        JsonNode body = readBody();

        assertFalse(
                body.get("success").booleanValue()
        );

        assertEquals(
                403,
                body.get("status").intValue()
        );

        assertEquals(
                "Forbidden",
                body.get("error").stringValue()
        );
    }

    @Test
    void shouldReturnGenericAccessDeniedMessage()
            throws Exception {

        forbidden();

        assertEquals(
                "You do not have permission to perform this operation",
                readBody().get("message").stringValue()
        );
    }

    @Test
    void shouldNotExposeAccessDeniedExceptionDetails()
            throws Exception {

        accessDeniedHandler.handle(
                request,
                response,
                new AccessDeniedException(
                        "sensitive-authorization-details"
                )
        );

        assertFalse(
                response.getContentAsString()
                        .contains(
                                "sensitive-authorization-details"
                        )
        );
    }

    @Test
    void shouldRejectMissingCsrfToken()
            throws Exception {

        request.setRequestURI("/api/auth/login");

        accessDeniedHandler.handle(
                request,
                response,
                new MissingCsrfTokenException(null)
        );

        assertEquals(
                403,
                response.getStatus()
        );

        assertEquals(
                "Missing or invalid CSRF token",
                readBody().get("message").stringValue()
        );
    }

    @Test
    void shouldRejectInvalidCsrfToken()
            throws Exception {

        request.setRequestURI("/api/auth/refresh");

        DefaultCsrfToken expectedToken =
                new DefaultCsrfToken(
                        "X-XSRF-TOKEN",
                        "_csrf",
                        "expected-csrf-token"
                );

        accessDeniedHandler.handle(
                request,
                response,
                new InvalidCsrfTokenException(
                        expectedToken,
                        "incorrect-csrf-token"
                )
        );

        assertEquals(
                403,
                response.getStatus()
        );

        assertEquals(
                "Missing or invalid CSRF token",
                readBody().get("message").stringValue()
        );
    }

    @Test
    void shouldNotExposeCsrfTokenValues()
            throws Exception {

        DefaultCsrfToken expectedToken =
                new DefaultCsrfToken(
                        "X-XSRF-TOKEN",
                        "_csrf",
                        "sensitive-expected-token"
                );

        accessDeniedHandler.handle(
                request,
                response,
                new InvalidCsrfTokenException(
                        expectedToken,
                        "sensitive-provided-token"
                )
        );

        String body =
                response.getContentAsString();

        assertFalse(
                body.contains(
                        "sensitive-expected-token"
                )
        );

        assertFalse(
                body.contains(
                        "sensitive-provided-token"
                )
        );
    }

    @Test
    void shouldReturnRequestPath()
            throws Exception {

        request.setRequestURI("/api/attendance");

        unauthorized();

        assertEquals(
                "/api/attendance",
                readBody().get("path").stringValue()
        );
    }

    @Test
    void shouldReturnErrorTimestamp()
            throws Exception {

        unauthorized();

        JsonNode timestamp =
                readBody().get("timestamp");

        assertNotNull(timestamp);

        assertFalse(timestamp.isNull());
    }

    @Test
    void shouldReturnJsonContentType()
            throws Exception {

        unauthorized();

        assertNotNull(
                response.getContentType()
        );

        assertTrue(
                response.getContentType()
                        .startsWith("application/json")
        );
    }

    @Test
    void shouldUseUtf8CharacterEncoding()
            throws Exception {

        unauthorized();

        assertEquals(
                "UTF-8",
                response.getCharacterEncoding()
        );
    }

    @Test
    void shouldPreventUnauthorizedResponseCaching()
            throws Exception {

        unauthorized();

        assertEquals(
                "no-store",
                response.getHeader(
                        HttpHeaders.CACHE_CONTROL
                )
        );

        assertEquals(
                "no-cache",
                response.getHeader(
                        HttpHeaders.PRAGMA
                )
        );
    }

    @Test
    void shouldPreventForbiddenResponseCaching()
            throws Exception {

        forbidden();

        assertEquals(
                "no-store",
                response.getHeader(
                        HttpHeaders.CACHE_CONTROL
                )
        );

        assertEquals(
                "no-cache",
                response.getHeader(
                        HttpHeaders.PRAGMA
                )
        );
    }

    @Test
    void shouldNotModifyCommittedUnauthorizedResponse()
            throws Exception {

        response.setStatus(200);

        response.getWriter()
                .write("existing-response");

        response.flushBuffer();

        unauthorized();

        assertEquals(
                200,
                response.getStatus()
        );

        assertEquals(
                "existing-response",
                response.getContentAsString()
        );
    }

    @Test
    void shouldNotModifyCommittedForbiddenResponse()
            throws Exception {

        response.setStatus(200);

        response.getWriter()
                .write("existing-response");

        response.flushBuffer();

        forbidden();

        assertEquals(
                200,
                response.getStatus()
        );

        assertEquals(
                "existing-response",
                response.getContentAsString()
        );
    }

    @Test
    void shouldNotWriteToCommittedResponse()
            throws Exception {

        response.getWriter()
                .write("original-body");

        response.flushBuffer();

        responseWriter.write(
                request,
                response,
                HttpStatus.UNAUTHORIZED,
                "Authentication is required"
        );

        assertEquals(
                "original-body",
                response.getContentAsString()
        );
    }

    @Test
    void shouldWriteCustomSecurityError()
            throws Exception {

        responseWriter.write(
                request,
                response,
                HttpStatus.FORBIDDEN,
                "Operation not permitted"
        );

        JsonNode body = readBody();

        assertEquals(
                403,
                response.getStatus()
        );

        assertEquals(
                "Operation not permitted",
                body.get("message").stringValue()
        );
    }

    @Test
    void shouldNotExposeStackTrace()
            throws Exception {

        unauthorized();

        JsonNode body = readBody();

        assertFalse(body.has("stackTrace"));

        assertFalse(body.has("trace"));

        assertFalse(body.has("exception"));
    }
}