package com.calibo.attendance.common.exception;

import org.springframework.http.HttpStatus;

public final class BadRequestException
        extends ApplicationException {

    private static final long serialVersionUID = 1L;

    public BadRequestException(
            String message) {

        super(HttpStatus.BAD_REQUEST, message);
    }

    public BadRequestException(
            String message,
            Throwable cause) {

        super(
                HttpStatus.BAD_REQUEST,
                message,
                cause
        );
    }
}