package com.calibo.attendance.common.exception;

import org.springframework.http.HttpStatus;

public final class BusinessRuleException
        extends ApplicationException {

    private static final long serialVersionUID = 1L;

    public BusinessRuleException(
            String message) {

        super(
                HttpStatus.valueOf(422),
                message
        );
    }
}