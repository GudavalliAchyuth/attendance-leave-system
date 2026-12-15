package com.calibo.attendance.common.exception;

import org.springframework.http.HttpStatus;

import java.util.Objects;

public abstract class ApplicationException
        extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final HttpStatus status;

    protected ApplicationException(
            HttpStatus status,
            String message) {

        super(validateMessage(message));

        this.status = validateStatus(status);
    }

    protected ApplicationException(
            HttpStatus status,
            String message,
            Throwable cause) {

        super(validateMessage(message), cause);

        this.status = validateStatus(status);
    }

    public HttpStatus getStatus() {
        return status;
    }

    private static HttpStatus validateStatus(
            HttpStatus status) {

        Objects.requireNonNull(
                status,
                "HTTP status must not be null"
        );

        if (!status.isError()) {
            throw new IllegalArgumentException(
                    "Application exception requires an error HTTP status"
            );
        }

        return status;
    }

    private static String validateMessage(
            String message) {

        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Exception message must not be blank"
            );
        }

        return message;
    }
}