package com.calibo.attendance.common.exception;

import org.springframework.http.HttpStatus;

public final class ConflictException
        extends ApplicationException {

    private static final long serialVersionUID = 1L;

    public ConflictException(
            String message) {

        super(
                HttpStatus.CONFLICT,
                message
        );
    }

    public ConflictException(
            String message,
            Throwable cause) {

        super(
                HttpStatus.CONFLICT,
                message,
                cause
        );
    }
}