
package com.calibo.attendance.common.exception;

import com.calibo.attendance.common.dto.ErrorResponse;
import com.calibo.attendance.common.dto.FieldErrorResponse;

import jakarta.validation.ConstraintViolationException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.mock.web.MockHttpServletRequest;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;

import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {

        handler = new GlobalExceptionHandler();

        request = new MockHttpServletRequest(
                "POST",
                "/api/test"
        );
    }

    private ErrorResponse assertResponse(
            ResponseEntity<ErrorResponse> response,
            int expectedStatus) {

        assertEquals(
                expectedStatus,
                response.getStatusCode().value()
        );

        ErrorResponse body = response.getBody();

        assertNotNull(body);

        assertFalse(body.success());

        assertEquals(
                expectedStatus,
                body.status()
        );

        assertEquals(
                "/api/test",
                body.path()
        );

        assertNotNull(body.timestamp());

        assertFalse(
                body.timestamp().isAfter(
                        Instant.now()
                )
        );

        assertNotNull(body.error());

        assertNotNull(body.message());

        assertNotNull(body.fieldErrors());

        return body;
    }

    private DataIntegrityViolationException databaseError(
            String sqlState) {

        return new DataIntegrityViolationException(
                "Internal SQL contains sensitive information",
                new SQLException(
                        "Sensitive database details",
                        sqlState
                )
        );
    }

    @Test
    void shouldHandleBadRequest() {

        var body = assertResponse(
                handler.handleApplicationException(
                        new BadRequestException("Invalid request"),
                        request
                ),
                400
        );

        assertEquals(
                "Invalid request",
                body.message()
        );
    }

    @Test
    void shouldHandleResourceNotFound() {

        var body = assertResponse(
                handler.handleApplicationException(
                        new ResourceNotFoundException(
                                "Learner not found"
                        ),
                        request
                ),
                404
        );

        assertEquals(
                "Not Found",
                body.error()
        );
    }

    @Test
    void shouldHandleDuplicateResource() {

        assertResponse(
                handler.handleApplicationException(
                        new DuplicateResourceException(
                                "Duplicate record"
                        ),
                        request
                ),
                409
        );
    }

    @Test
    void shouldHandleBusinessRuleViolation() {

        var body = assertResponse(
                handler.handleApplicationException(
                        new BusinessRuleException(
                                "Attendance marking is not allowed"
                        ),
                        request
                ),
                422
        );

        assertEquals(
                "Unprocessable Content",
                body.error()
        );
    }

    @Test
    void shouldHandleUnauthorizedException() {

        assertResponse(
                handler.handleApplicationException(
                        new UnauthorizedException(),
                        request
                ),
                401
        );
    }

    @Test
    void shouldHandleForbiddenException() {

        assertResponse(
                handler.handleApplicationException(
                        new ForbiddenException(),
                        request
                ),
                403
        );
    }

    @Test
    void shouldHandleConflictException() {

        assertResponse(
                handler.handleApplicationException(
                        new ConflictException(
                                "Record conflict"
                        ),
                        request
                ),
                409
        );
    }

    @Test
    void shouldHandleAuthenticationFailureSafely() {

        var body = assertResponse(
                handler.handleAuthentication(
                        new BadCredentialsException(
                                "Sensitive credential details"
                        ),
                        request
                ),
                401
        );

        assertEquals(
                "Authentication failed",
                body.message()
        );

        assertFalse(
                body.toString().contains(
                        "Sensitive credential details"
                )
        );
    }

    @Test
    void shouldHandleAccessDeniedSafely() {

        var body = assertResponse(
                handler.handleAccessDenied(
                        new AccessDeniedException(
                                "Internal authorization details"
                        ),
                        request
                ),
                403
        );

        assertFalse(
                body.toString().contains(
                        "Internal authorization details"
                )
        );
    }

    @Test
    void shouldHandleUniqueConstraintViolation() {

        var body = assertResponse(
                handler.handleDataIntegrityViolation(
                        databaseError("23505"),
                        request
                ),
                409
        );

        assertEquals(
                "A record with the same unique value already exists",
                body.message()
        );
    }

    @Test
    void shouldHandleForeignKeyViolation() {

        assertResponse(
                handler.handleDataIntegrityViolation(
                        databaseError("23503"),
                        request
                ),
                409
        );
    }

    @Test
    void shouldHandleExclusionConstraintViolation() {

        var body = assertResponse(
                handler.handleDataIntegrityViolation(
                        databaseError("23P01"),
                        request
                ),
                409
        );

        assertTrue(
                body.message().contains("date range")
        );
    }

    @Test
    void shouldHandleCheckConstraintViolation() {

        assertResponse(
                handler.handleDataIntegrityViolation(
                        databaseError("23514"),
                        request
                ),
                409
        );
    }

    @Test
    void shouldHandleUnknownIntegrityViolation() {

        assertResponse(
                handler.handleDataIntegrityViolation(
                        databaseError("99999"),
                        request
                ),
                500
        );
    }

    @Test
    void shouldHandleMissingSqlState() {

        assertResponse(
                handler.handleDataIntegrityViolation(
                        new DataIntegrityViolationException(
                                "Internal database failure"
                        ),
                        request
                ),
                500
        );
    }

    @Test
    void shouldNotExposeDatabaseDetails() {

        var body = assertResponse(
                handler.handleDataIntegrityViolation(
                        databaseError("23505"),
                        request
                ),
                409
        );

        assertFalse(
                body.toString().contains(
                        "Sensitive database details"
                )
        );

        assertFalse(
                body.toString().contains(
                        "Internal SQL"
                )
        );

        assertFalse(
                body.toString().contains("23505")
        );
    }

    @Test
    void shouldHandleOptimisticLocking() {

        var body = assertResponse(
                handler.handleOptimisticLocking(
                        new OptimisticLockingFailureException(
                                "Internal entity details"
                        ),
                        request
                ),
                409
        );

        assertTrue(
                body.message().contains("Refresh")
        );
    }

    @Test
    void shouldHandlePessimisticLocking() {

        var body = assertResponse(
                handler.handlePessimisticLocking(
                        new PessimisticLockingFailureException(
                                "Internal lock details"
                        ),
                        request
                ),
                409
        );

        assertTrue(
                body.message().contains("try again")
        );
    }

    @Test
    void shouldHandleDatabaseUnavailable() {

        var body = assertResponse(
                handler.handleDatabaseUnavailable(
                        new DataAccessResourceFailureException(
                                "Sensitive database connection details"
                        ),
                        request
                ),
                503
        );

        assertFalse(
                body.toString().contains(
                        "Sensitive database connection details"
                )
        );
    }

    @Test
    void shouldHandleUnexpectedExceptionSafely() {

        var body = assertResponse(
                handler.handleUnexpectedException(
                        new RuntimeException(
                                "Sensitive internal failure"
                        ),
                        request
                ),
                500
        );

        assertEquals(
                "An unexpected error occurred",
                body.message()
        );

        assertFalse(
                body.toString().contains(
                        "Sensitive internal failure"
                )
        );
    }

    @Test
    void shouldTreatUnexpectedIllegalArgumentAsServerError() {

        assertResponse(
                handler.handleUnexpectedException(
                        new IllegalArgumentException(
                                "Internal programming defect"
                        ),
                        request
                ),
                500
        );
    }

    @Test
    void shouldTreatInternalConstraintViolationAsServerError() {

        var body = assertResponse(
                handler.handleConstraintViolation(
                        new ConstraintViolationException(
                                "Sensitive entity details",
                                Set.of()
                        ),
                        request
                ),
                500
        );

        assertTrue(body.fieldErrors().isEmpty());

        assertFalse(
                body.toString().contains(
                        "Sensitive entity details"
                )
        );
    }

    @Test
    void shouldHandleMissingRequestParameter() {

        var body = assertResponse(
                handler.handleMissingParameter(
                        new MissingServletRequestParameterException(
                                "batchId",
                                "Long"
                        ),
                        request
                ),
                400
        );

        assertEquals(
                "batchId",
                body.fieldErrors().getFirst().field()
        );
    }

    @Test
    void shouldHandleParameterTypeMismatch() {

        var exception = mock(
                MethodArgumentTypeMismatchException.class
        );

        when(exception.getName())
                .thenReturn("learnerId");

        var body = assertResponse(
                handler.handleTypeMismatch(
                        exception,
                        request
                ),
                400
        );

        assertEquals(
                "learnerId",
                body.fieldErrors().getFirst().field()
        );
    }

    @Test
    void shouldHandleOversizedUpload() {

        var body = assertResponse(
                handler.handleMaxUploadSize(
                        new MaxUploadSizeExceededException(
                                1024L
                        ),
                        request
                ),
                413
        );

        assertEquals(
                "Payload Too Large",
                body.error()
        );
    }

    @Test
    void shouldExcludeQueryStringFromErrorPath() {

        request.setQueryString(
                "token=sensitive-token"
        );

        var body = assertResponse(
                handler.handleApplicationException(
                        new BadRequestException(
                                "Invalid request"
                        ),
                        request
                ),
                400
        );

        assertFalse(
                body.path().contains(
                        "sensitive-token"
                )
        );
    }

    @Test
    void shouldReturnEmptyFieldErrorsForGeneralError() {

        var body = assertResponse(
                handler.handleApplicationException(
                        new ConflictException("Conflict"),
                        request
                ),
                409
        );

        assertTrue(body.fieldErrors().isEmpty());
    }

    @Test
    void shouldSortAndDeduplicateValidationErrors() {

        var bindingResult =
                new BeanPropertyBindingResult(
                        new Object(),
                        "request"
                );

        bindingResult.addError(
                new FieldError(
                        "request",
                        "username",
                        "Username is required"
                )
        );

        bindingResult.addError(
                new FieldError(
                        "request",
                        "email",
                        "Invalid email"
                )
        );

        bindingResult.addError(
                new FieldError(
                        "request",
                        "email",
                        "Invalid email"
                )
        );

        var exception = mock(
                MethodArgumentNotValidException.class
        );

        when(exception.getBindingResult())
                .thenReturn(bindingResult);

        var body = assertResponse(
                handler.handleMethodArgumentNotValid(
                        exception,
                        request
                ),
                400
        );

        assertEquals(
                List.of(
                        new FieldErrorResponse(
                                "email",
                                "Invalid email"
                        ),
                        new FieldErrorResponse(
                                "username",
                                "Username is required"
                        )
                ),
                body.fieldErrors()
        );
    }

    @Test
    void shouldHandleGlobalValidationError() {

        var bindingResult =
                new BeanPropertyBindingResult(
                        new Object(),
                        "request"
                );

        bindingResult.addError(
                new ObjectError(
                        "request",
                        "Invalid date range"
                )
        );

        var exception = mock(
                MethodArgumentNotValidException.class
        );

        when(exception.getBindingResult())
                .thenReturn(bindingResult);

        var body = assertResponse(
                handler.handleMethodArgumentNotValid(
                        exception,
                        request
                ),
                400
        );

        assertEquals(
                "_global",
                body.fieldErrors().getFirst().field()
        );
    }

    @Test
    void shouldHideRejectedBindingValues() {

        var bindingResult =
                new BeanPropertyBindingResult(
                        new Object(),
                        "request"
                );

        bindingResult.addError(
                new FieldError(
                        "request",
                        "password",
                        "secret-password",
                        true,
                        null,
                        null,
                        "Rejected value: secret-password"
                )
        );

        var exception = mock(
                MethodArgumentNotValidException.class
        );

        when(exception.getBindingResult())
                .thenReturn(bindingResult);

        var body = assertResponse(
                handler.handleMethodArgumentNotValid(
                        exception,
                        request
                ),
                400
        );

        assertEquals(
                "Invalid value or data type",
                body.fieldErrors().getFirst().message()
        );

        assertFalse(
                body.toString().contains(
                        "secret-password"
                )
        );
    }
}
