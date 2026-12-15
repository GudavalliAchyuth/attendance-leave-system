package com.calibo.attendance.common.exception;

import org.springframework.http.HttpStatus;

public final class ResourceNotFoundException
        extends ApplicationException {

    private static final long serialVersionUID = 1L;

    public ResourceNotFoundException(
            String message) {

        super(HttpStatus.NOT_FOUND, message);
    }

    public ResourceNotFoundException(
            String resourceName,
            Long resourceId) {

        this(resourceName
                + " not found with ID: "
                + resourceId);
    }
}