package com.calibo.attendance.common.exception;

import org.springframework.http.HttpStatus;

public final class ForbiddenException
        extends ApplicationException {

    private static final long serialVersionUID = 1L;

    public ForbiddenException() {

        super(
                HttpStatus.FORBIDDEN,
                "You do not have permission to perform this operation"
        );
    }

    public ForbiddenException(
            String message) {

        super(
                HttpStatus.FORBIDDEN,
                message
        );
    }
}