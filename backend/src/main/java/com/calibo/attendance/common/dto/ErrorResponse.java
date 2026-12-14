package com.calibo.attendance.common.dto;

import java.time.Instant;
import java.util.List;

public record ErrorResponse(
        boolean success,
        int status,
        String error,
        String message,
        String path,
        Instant timestamp,
        List<FieldErrorResponse> fieldErrors
) {

    public ErrorResponse {
        fieldErrors = fieldErrors == null
                ? List.of()
                : List.copyOf(fieldErrors);
    }

    public static ErrorResponse of(
            int status,
            String error,
            String message,
            String path) {

        return of(
                status,
                error,
                message,
                path,
                List.of()
        );
    }

    public static ErrorResponse of(
            int status,
            String error,
            String message,
            String path,
            List<FieldErrorResponse> fieldErrors) {

        return new ErrorResponse(
                false,
                status,
                error,
                message,
                path,
                Instant.now(),
                fieldErrors
        );
    }
}