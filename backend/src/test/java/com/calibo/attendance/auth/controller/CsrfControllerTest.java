package com.calibo.attendance.auth.controller;

import com.calibo.attendance.auth.dto.CsrfTokenResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;

import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.DefaultCsrfToken;

import static org.junit.jupiter.api.Assertions.*;

class CsrfControllerTest {

    private static final String HEADER_NAME =
            "X-XSRF-TOKEN";

    private static final String PARAMETER_NAME =
            "_csrf";

    private static final String TOKEN =
            "test-csrf-token-value";

    private CsrfController csrfController;

    private CsrfToken csrfToken;

    @BeforeEach
    void setUp() {

        csrfController = new CsrfController();

        csrfToken = new DefaultCsrfToken(
                HEADER_NAME,
                PARAMETER_NAME,
                TOKEN
        );
    }

    @Test
    void shouldReturnSuccessfulHttpStatus() {

        var response =
                csrfController.getCsrfToken(csrfToken);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );
    }

    @Test
    void shouldReturnNonNullResponseBody() {

        var response =
                csrfController.getCsrfToken(csrfToken);

        assertNotNull(response.getBody());

        assertNotNull(response.getBody().data());
    }

    @Test
    void shouldReturnSuccessfulApiResponse() {

        var response =
                csrfController.getCsrfToken(csrfToken);

        assertTrue(
                response.getBody().success()
        );
    }

    @Test
    void shouldReturnCorrectSuccessMessage() {

        var response =
                csrfController.getCsrfToken(csrfToken);

        assertEquals(
                "CSRF token generated successfully",
                response.getBody().message()
        );
    }

    @Test
    void shouldReturnCorrectHeaderName() {

        var response =
                csrfController.getCsrfToken(csrfToken);

        assertEquals(
                HEADER_NAME,
                response.getBody().data().headerName()
        );
    }

    @Test
    void shouldReturnCorrectParameterName() {

        var response =
                csrfController.getCsrfToken(csrfToken);

        assertEquals(
                PARAMETER_NAME,
                response.getBody().data().parameterName()
        );
    }

    @Test
    void shouldReturnCorrectTokenValue() {

        var response =
                csrfController.getCsrfToken(csrfToken);

        assertEquals(
                TOKEN,
                response.getBody().data().token()
        );
    }

    @Test
    void shouldPreventResponseCaching() {

        var response =
                csrfController.getCsrfToken(csrfToken);

        assertEquals(
                "no-store",
                response.getHeaders()
                        .getFirst(HttpHeaders.CACHE_CONTROL)
        );
    }

    @Test
    void shouldSetPragmaNoCache() {

        var response =
                csrfController.getCsrfToken(csrfToken);

        assertEquals(
                "no-cache",
                response.getHeaders()
                        .getFirst(HttpHeaders.PRAGMA)
        );
    }

    @Test
    void shouldPreserveCustomHeaderName() {

        CsrfToken customToken =
                new DefaultCsrfToken(
                        "X-CUSTOM-CSRF",
                        PARAMETER_NAME,
                        TOKEN
                );

        var response =
                csrfController.getCsrfToken(customToken);

        assertEquals(
                "X-CUSTOM-CSRF",
                response.getBody().data().headerName()
        );
    }

    @Test
    void shouldPreserveCustomParameterName() {

        CsrfToken customToken =
                new DefaultCsrfToken(
                        HEADER_NAME,
                        "custom_csrf",
                        TOKEN
                );

        var response =
                csrfController.getCsrfToken(customToken);

        assertEquals(
                "custom_csrf",
                response.getBody().data().parameterName()
        );
    }

    @Test
    void shouldReturnSuppliedTokenWithoutModification() {

        String suppliedToken =
                "masked-csrf-token-123456789";

        CsrfToken customToken =
                new DefaultCsrfToken(
                        HEADER_NAME,
                        PARAMETER_NAME,
                        suppliedToken
                );

        var response =
                csrfController.getCsrfToken(customToken);

        assertEquals(
                suppliedToken,
                response.getBody().data().token()
        );
    }

    @Test
    void shouldReturnResponseTimestamp() {

        var response =
                csrfController.getCsrfToken(csrfToken);

        assertNotNull(
                response.getBody().timestamp()
        );
    }

    @Test
    void shouldProtectTokenInDtoToString() {

        CsrfTokenResponse response =
                new CsrfTokenResponse(
                        HEADER_NAME,
                        PARAMETER_NAME,
                        TOKEN
                );

        assertFalse(
                response.toString().contains(TOKEN)
        );
    }

    @Test
    void shouldProtectTokenInApiResponseToString() {

        var response =
                csrfController.getCsrfToken(csrfToken);

        assertFalse(
                response.getBody()
                        .toString()
                        .contains(TOKEN)
        );
    }
}