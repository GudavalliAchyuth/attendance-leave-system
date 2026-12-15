package com.calibo.attendance.common.exception;

import org.springframework.http.HttpStatus;

public final class DuplicateResourceException
        extends ApplicationException {

    private static final long serialVersionUID = 1L;

    public DuplicateResourceException(
            String message) {

        super(HttpStatus.CONFLICT, message);
    }

    public DuplicateResourceException(
            String message,
            Throwable cause) {

        super(HttpStatus.CONFLICT, message, cause);
    }
}