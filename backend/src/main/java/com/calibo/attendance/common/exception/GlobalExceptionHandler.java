package com.calibo.attendance.common.exception;

import com.calibo.attendance.common.dto.ErrorResponse;
import com.calibo.attendance.common.dto.FieldErrorResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;

import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;

import org.springframework.validation.FieldError;

import org.springframework.web.ErrorResponseException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;

import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.sql.SQLException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(
                    GlobalExceptionHandler.class
            );

    /*
     * 1. Custom application exceptions
     */

    @ExceptionHandler(com.calibo.attendance.auth.security.AuthRateLimiter.Limited.class)
    public ResponseEntity<ErrorResponse> handleAuthRateLimit(
            com.calibo.attendance.auth.security.AuthRateLimiter.Limited exception,
            HttpServletRequest request) {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.RETRY_AFTER, Long.toString(exception.retryAfterSeconds()));
        headers.setCacheControl("no-store");
        return buildResponse(HttpStatus.TOO_MANY_REQUESTS,
                "Too many requests. Please try again later", request, List.of(), headers);
    }

    @ExceptionHandler(ApplicationException.class)
    public ResponseEntity<ErrorResponse>
    handleApplicationException(
            ApplicationException exception,
            HttpServletRequest request) {

        return buildResponse(
                exception.getStatus(),
                exception.getMessage(),
                request
        );
    }

    /*
     * 2. Request body validation
     */

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse>
    handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception,
            HttpServletRequest request) {

        List<FieldErrorResponse> errors =
                new ArrayList<>();

        exception.getBindingResult()
                .getFieldErrors()
                .forEach(error -> errors.add(
                        new FieldErrorResponse(
                                error.getField(),
                                validationMessage(error)
                        )
                ));

        exception.getBindingResult()
                .getGlobalErrors()
                .forEach(error -> errors.add(
                        new FieldErrorResponse(
                                "_global",
                                safeValidationMessage(
                                        error.getDefaultMessage()
                                )
                        )
                ));

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Request validation failed",
                request,
                normalizeErrors(errors)
        );
    }

    /*
     * 3. Controller method validation
     */

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse>
    handleMethodValidation(
            HandlerMethodValidationException exception,
            HttpServletRequest request) {

        if (exception.isForReturnValue()) {

            log.error(
                    "Controller return value validation failed"
            );

            return buildResponse(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "An unexpected error occurred",
                    request
            );
        }

        List<FieldErrorResponse> errors =
                new ArrayList<>();

        exception.getParameterValidationResults()
                .forEach(result -> {

                    String parameterName =
                            result.getMethodParameter()
                                    .getParameterName();

                    if (parameterName == null) {
                        parameterName = "parameter";
                    }

                    final String fieldName =
                            parameterName;

                    result.getResolvableErrors()
                            .forEach(error -> {

                                if (error instanceof
                                        FieldError fieldError) {

                                    errors.add(
                                            new FieldErrorResponse(
                                                    fieldError.getField(),
                                                    validationMessage(
                                                            fieldError
                                                    )
                                            )
                                    );

                                } else {

                                    errors.add(
                                            new FieldErrorResponse(
                                                    fieldName,
                                                    safeValidationMessage(
                                                            error.getDefaultMessage()
                                                    )
                                            )
                                    );
                                }
                            });
                });

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Request parameter validation failed",
                request,
                normalizeErrors(errors)
        );
    }

    /*
     * 4. Bean Validation constraint violations
     *
     * A constraint violation may originate from
     * internal service or entity validation.
     * Do not automatically expose it as a client error.
     */

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse>
    handleConstraintViolation(
            ConstraintViolationException exception,
            HttpServletRequest request) {

        log.error(
                "Unexpected internal constraint validation failure"
        );

        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected validation error occurred",
                request
        );
    }

    /*
     * 5. Invalid or malformed JSON
     */

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse>
    handleUnreadableMessage(
            HttpMessageNotReadableException exception,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Malformed JSON or invalid request body",
                request
        );
    }

    /*
     * 6. Invalid parameter types
     */

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse>
    handleTypeMismatch(
            MethodArgumentTypeMismatchException exception,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Invalid request parameter",
                request,
                List.of(
                        new FieldErrorResponse(
                                exception.getName(),
                                "Invalid value or data type"
                        )
                )
        );
    }

    /*
     * 7. Missing request parameters
     */

    @ExceptionHandler(
            MissingServletRequestParameterException.class
    )
    public ResponseEntity<ErrorResponse>
    handleMissingParameter(
            MissingServletRequestParameterException exception,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Required request parameter is missing",
                request,
                List.of(
                        new FieldErrorResponse(
                                exception.getParameterName(),
                                "This parameter is required"
                        )
                )
        );
    }

    /*
     * 8. Missing request headers
     */

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ErrorResponse>
    handleMissingHeader(
            MissingRequestHeaderException exception,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Required request header is missing",
                request,
                List.of(
                        new FieldErrorResponse(
                                exception.getHeaderName(),
                                "This header is required"
                        )
                )
        );
    }

    /*
     * 9. Missing multipart request parts
     */

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErrorResponse>
    handleMissingRequestPart(
            MissingServletRequestPartException exception,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "Required request part is missing",
                request,
                List.of(
                        new FieldErrorResponse(
                                exception.getRequestPartName(),
                                "This request part is required"
                        )
                )
        );
    }

    /*
     * 10. Authentication failures
     */

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse>
    handleAuthentication(
            AuthenticationException exception,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.UNAUTHORIZED,
                "Authentication failed",
                request
        );
    }

    /*
     * 11. Authorization failures
     */

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse>
    handleAccessDenied(
            AccessDeniedException exception,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.FORBIDDEN,
                "You do not have permission to perform this operation",
                request
        );
    }

    /*
     * 12. Database integrity violations
     */

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse>
    handleDataIntegrityViolation(
            DataIntegrityViolationException exception,
            HttpServletRequest request) {

        String sqlState = findSqlState(exception);

        if (sqlState != null) {

            switch (sqlState) {

                case "23505":
                    return buildResponse(
                            HttpStatus.CONFLICT,
                            "A record with the same unique value already exists",
                            request
                    );

                case "23503":
                    return buildResponse(
                            HttpStatus.CONFLICT,
                            "The operation conflicts with a related record",
                            request
                    );

                case "23P01":
                    return buildResponse(
                            HttpStatus.CONFLICT,
                            "The operation conflicts with an existing record or date range",
                            request
                    );

                case "23514":
                    return buildResponse(
                            HttpStatus.CONFLICT,
                            "The operation violates a data integrity rule",
                            request
                    );

                default:
                    break;
            }
        }

        log.error(
                "Unexpected database integrity violation; SQL state: {}",
                sqlState
        );

        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Unable to complete the requested operation",
                request
        );
    }

    /*
     * 13. Optimistic locking conflicts
     */

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse>
    handleOptimisticLocking(
            OptimisticLockingFailureException exception,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.CONFLICT,
                "The record has been modified. Refresh the data and try again",
                request
        );
    }

    /*
     * 14. Pessimistic locking conflicts
     */

    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse>
    handlePessimisticLocking(
            PessimisticLockingFailureException exception,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.CONFLICT,
                "The record is temporarily busy. Please try again",
                request
        );
    }

    /*
     * 15. Database availability failures
     */

    @ExceptionHandler(DataAccessResourceFailureException.class)
    public ResponseEntity<ErrorResponse>
    handleDatabaseUnavailable(
            DataAccessResourceFailureException exception,
            HttpServletRequest request) {

        log.error(
                "Database resource unavailable; exception type: {}",
                exception.getClass().getSimpleName()
        );

        return buildResponse(
                HttpStatus.SERVICE_UNAVAILABLE,
                "The service is temporarily unavailable. Please try again later",
                request
        );
    }

    /*
     * 16. Unsupported HTTP methods
     */

    @ExceptionHandler(
            HttpRequestMethodNotSupportedException.class
    )
    public ResponseEntity<ErrorResponse>
    handleMethodNotSupported(
            HttpRequestMethodNotSupportedException exception,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.METHOD_NOT_ALLOWED,
                "The HTTP method is not supported for this endpoint",
                request,
                List.of(),
                exception.getHeaders()
        );
    }

    /*
     * 17. Unsupported request content types
     */

    @ExceptionHandler(
            HttpMediaTypeNotSupportedException.class
    )
    public ResponseEntity<ErrorResponse>
    handleMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException exception,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                "The request content type is not supported",
                request,
                List.of(),
                exception.getHeaders()
        );
    }

    /*
     * 18. Unsupported response content types
     */

    @ExceptionHandler(
            HttpMediaTypeNotAcceptableException.class
    )
    public ResponseEntity<ErrorResponse>
    handleMediaTypeNotAcceptable(
            HttpMediaTypeNotAcceptableException exception,
            HttpServletRequest request) {

        return ResponseEntity
                .status(HttpStatus.NOT_ACCEPTABLE)
                .headers(exception.getHeaders())
                .build();
    }

    /*
     * 19. Unknown endpoints
     */

    @ExceptionHandler({
            NoHandlerFoundException.class,
            NoResourceFoundException.class
    })
    public ResponseEntity<ErrorResponse>
    handleEndpointNotFound(
            Exception exception,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.NOT_FOUND,
                "The requested endpoint was not found",
                request
        );
    }

    /*
     * 20. Oversized file uploads
     */

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse>
    handleMaxUploadSize(
            MaxUploadSizeExceededException exception,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.valueOf(413),
                "The uploaded file exceeds the permitted size",
                request
        );
    }

    /*
     * 21. Other Spring HTTP exceptions
     */

    @ExceptionHandler(ErrorResponseException.class)
    public ResponseEntity<ErrorResponse>
    handleSpringErrorResponse(
            ErrorResponseException exception,
            HttpServletRequest request) {

        HttpStatusCode status =
                exception.getStatusCode();

        if (status.is5xxServerError()) {

            log.error(
                    "Spring HTTP server error; status: {}, type: {}",
                    status.value(),
                    exception.getClass().getSimpleName()
            );
        }

        return buildResponse(
                status,
                defaultMessage(status),
                request,
                List.of(),
                exception.getHeaders()
        );
    }

    /*
     * 22. Unexpected application exceptions
     */

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse>
    handleUnexpectedException(
            Exception exception,
            HttpServletRequest request) {

        log.error(
                "Unhandled application exception; type: {}",
                exception.getClass().getName()
        );

        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred",
                request
        );
    }

    /*
     * Shared response builders
     */

    private ResponseEntity<ErrorResponse> buildResponse(
            HttpStatusCode status,
            String message,
            HttpServletRequest request) {

        return buildResponse(
                status,
                message,
                request,
                List.of()
        );
    }

    private ResponseEntity<ErrorResponse> buildResponse(
            HttpStatusCode status,
            String message,
            HttpServletRequest request,
            List<FieldErrorResponse> fieldErrors) {

        return buildResponse(
                status,
                message,
                request,
                fieldErrors,
                HttpHeaders.EMPTY
        );
    }

    private ResponseEntity<ErrorResponse> buildResponse(
            HttpStatusCode status,
            String message,
            HttpServletRequest request,
            List<FieldErrorResponse> fieldErrors,
            HttpHeaders headers) {

        ErrorResponse response = ErrorResponse.of(
                status.value(),
                resolveReasonPhrase(status),
                message,
                request.getRequestURI(),
                fieldErrors
        );

        return ResponseEntity
                .status(status)
                .headers(headers)
                .body(response);
    }

    /*
     * HTTP status descriptions
     */

    private String resolveReasonPhrase(
            HttpStatusCode status) {

        if (status.value() == 422) {
            return "Unprocessable Content";
        }

        if (status.value() == 413) {
            return "Payload Too Large";
        }

        HttpStatus resolved =
                HttpStatus.resolve(status.value());

        if (resolved != null) {
            return resolved.getReasonPhrase();
        }

        return "HTTP Error";
    }

    private String defaultMessage(
            HttpStatusCode status) {

        if (status.is5xxServerError()) {
            return "An unexpected error occurred";
        }

        return resolveReasonPhrase(status);
    }

    /*
     * Validation message helpers
     */

    private String validationMessage(
            FieldError error) {

        if (error.isBindingFailure()) {
            return "Invalid value or data type";
        }

        return safeValidationMessage(
                error.getDefaultMessage()
        );
    }

    private String safeValidationMessage(
            String message) {

        if (message == null || message.isBlank()) {
            return "Invalid value";
        }

        return message;
    }

    private List<FieldErrorResponse> normalizeErrors(
            List<FieldErrorResponse> errors) {

        return errors.stream()
                .distinct()
                .sorted(
                        Comparator
                                .comparing(
                                        FieldErrorResponse::field
                                )
                                .thenComparing(
                                        FieldErrorResponse::message
                                )
                )
                .toList();
    }

    /*
     * PostgreSQL SQL state extraction
     */

    private String findSqlState(
            Throwable exception) {

        Throwable current = exception;

        int depth = 0;

        while (current != null && depth < 20) {

            if (current instanceof SQLException sqlException) {

                String state =
                        sqlException.getSQLState();

                if (state != null) {
                    return state;
                }
            }

            current = current.getCause();

            depth++;
        }

        return null;
    }
}
