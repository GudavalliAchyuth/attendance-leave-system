package com.calibo.attendance.common.validation;

import java.time.LocalDate;

public final class ValidationUtils {

    private ValidationUtils() {
    }

    public static <T> T requireNonNull(
            T value,
            String fieldName) {

        if (value == null) {
            throw new IllegalArgumentException(
                    fieldName + " is required"
            );
        }

        return value;
    }

    public static String requireNonBlank(
            String value,
            String fieldName) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " must not be blank"
            );
        }

        return value;
    }

    public static long requirePositiveId(
            Long id,
            String fieldName) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be a positive identifier"
            );
        }

        return id;
    }

    public static void requireDateRange(
            LocalDate startDate,
            LocalDate endDate) {

        requireNonNull(startDate, "Start date");
        requireNonNull(endDate, "End date");

        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException(
                    "End date must not be before start date"
            );
        }
    }

    public static String requireMaxLength(
            String value,
            int maxLength,
            String fieldName) {

        if (maxLength < 1) {
            throw new IllegalArgumentException(
                    "Maximum length must be positive"
            );
        }

        if (value != null &&
                value.codePointCount(0, value.length()) > maxLength) {

            throw new IllegalArgumentException(
                    fieldName + " must not exceed "
                            + maxLength + " characters"
            );
        }

        return value;
    }

    public static void requireCondition(
            boolean condition,
            String message) {

        if (!condition) {
            throw new IllegalArgumentException(message);
        }
    }
}