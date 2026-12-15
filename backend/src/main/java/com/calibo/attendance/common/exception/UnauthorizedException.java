package com.calibo.attendance.common.exception;

import org.springframework.http.HttpStatus;

public final class UnauthorizedException
        extends ApplicationException {

    private static final long serialVersionUID = 1L;

    public UnauthorizedException() {

        super(
                HttpStatus.UNAUTHORIZED,
                "Authentication is required"
        );
    }

    public UnauthorizedException(
            String message) {

        super(
                HttpStatus.UNAUTHORIZED,
                message
        );
    }
}