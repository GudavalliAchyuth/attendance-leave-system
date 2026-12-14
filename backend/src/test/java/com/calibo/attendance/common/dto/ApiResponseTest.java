package com.calibo.attendance.common.dto;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ApiResponseTest {

    @Test
    void shouldCreateSuccessfulResponseWithData() {

        ApiResponse<String> response =
                ApiResponse.success("Success", "Test data");

        assertTrue(response.success());
        assertEquals("Success", response.message());
        assertEquals("Test data", response.data());
        assertNotNull(response.timestamp());
    }

    @Test
    void shouldCreateSuccessfulResponseWithoutData() {

        ApiResponse<Void> response =
                ApiResponse.success("Operation completed");

        assertTrue(response.success());
        assertEquals(
                "Operation completed",
                response.message()
        );
        assertNull(response.data());
        assertNotNull(response.timestamp());
    }

    @Test
    void shouldSupportGenericData() {

        Map<String, Integer> data = Map.of(
                "present", 18,
                "absent", 2
        );

        ApiResponse<Map<String, Integer>> response =
                ApiResponse.success("Attendance retrieved", data);

        assertEquals(18, response.data().get("present"));
        assertEquals(2, response.data().get("absent"));
    }

    @Test
    void shouldGenerateResponseTimestamp() {

        Instant before = Instant.now();

        ApiResponse<Void> response =
                ApiResponse.success("Success");

        Instant after = Instant.now();

        assertFalse(response.timestamp().isBefore(before));
        assertFalse(response.timestamp().isAfter(after));
    }

    @Test
    void shouldCreateStandardErrorResponse() {

        ErrorResponse response = ErrorResponse.of(
                404,
                "RESOURCE_NOT_FOUND",
                "Learner not found",
                "/api/learners/100"
        );

        assertFalse(response.success());
        assertEquals(404, response.status());
        assertEquals("RESOURCE_NOT_FOUND", response.error());
        assertEquals("Learner not found", response.message());
        assertEquals("/api/learners/100", response.path());
        assertNotNull(response.timestamp());
        assertTrue(response.fieldErrors().isEmpty());
    }

    @Test
    void shouldCreateFieldValidationError() {

        FieldErrorResponse error = new FieldErrorResponse(
                "email",
                "Email address is invalid"
        );

        assertEquals("email", error.field());
        assertEquals(
                "Email address is invalid",
                error.message()
        );
    }

    @Test
    void shouldIncludeMultipleFieldErrors() {

        List<FieldErrorResponse> errors = List.of(
                new FieldErrorResponse(
                        "username",
                        "Username is required"
                ),
                new FieldErrorResponse(
                        "password",
                        "Password is required"
                )
        );

        ErrorResponse response = ErrorResponse.of(
                400,
                "VALIDATION_ERROR",
                "Request validation failed",
                "/api/auth/login",
                errors
        );

        assertFalse(response.success());
        assertEquals(400, response.status());
        assertEquals(2, response.fieldErrors().size());
        assertEquals(errors, response.fieldErrors());
    }

    @Test
    void shouldHandleNullFieldErrors() {

        ErrorResponse response = ErrorResponse.of(
                400,
                "BAD_REQUEST",
                "Invalid request",
                "/api/test",
                null
        );

        assertNotNull(response.fieldErrors());
        assertTrue(response.fieldErrors().isEmpty());
    }

    @Test
    void shouldProtectFieldErrorsFromExternalModification() {

        List<FieldErrorResponse> errors = new ArrayList<>();

        errors.add(
                new FieldErrorResponse(
                        "email",
                        "Invalid email"
                )
        );

        ErrorResponse response = ErrorResponse.of(
                400,
                "VALIDATION_ERROR",
                "Invalid request",
                "/api/test",
                errors
        );

        errors.clear();

        assertEquals(1, response.fieldErrors().size());
    }

    @Test
    void shouldPreventModificationOfFieldErrors() {

        ErrorResponse response = ErrorResponse.of(
                400,
                "VALIDATION_ERROR",
                "Invalid request",
                "/api/test"
        );

        assertThrows(
                UnsupportedOperationException.class,
                () -> response.fieldErrors().add(
                        new FieldErrorResponse(
                                "email",
                                "Invalid email"
                        )
                )
        );
    }
}