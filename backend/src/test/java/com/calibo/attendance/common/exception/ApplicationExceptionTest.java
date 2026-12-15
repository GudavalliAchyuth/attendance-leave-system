
package com.calibo.attendance.common.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationExceptionTest {

    @Test
    void resourceNotFoundShouldReturn404() {

        var exception =
                new ResourceNotFoundException(
                        "Learner not found"
                );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatus()
        );

        assertEquals(
                "Learner not found",
                exception.getMessage()
        );
    }

    @Test
    void resourceNotFoundShouldIncludeResourceId() {

        var exception =
                new ResourceNotFoundException(
                        "Learner",
                        101L
                );

        assertEquals(
                "Learner not found with ID: 101",
                exception.getMessage()
        );
    }

    @Test
    void duplicateResourceShouldReturn409() {

        var exception =
                new DuplicateResourceException(
                        "Username already exists"
                );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatus()
        );

        assertEquals(
                "Username already exists",
                exception.getMessage()
        );
    }

    @Test
    void duplicateResourceShouldPreserveCause() {

        var cause = new RuntimeException(
                "Internal database error"
        );

        var exception =
                new DuplicateResourceException(
                        "Duplicate record",
                        cause
                );

        assertSame(cause, exception.getCause());
    }

    @Test
    void businessRuleShouldReturn422() {

        var exception =
                new BusinessRuleException(
                        "Attendance cannot be marked on a holiday"
                );

        assertEquals(
                422,
                exception.getStatus().value()
        );

        assertEquals(
                "Attendance cannot be marked on a holiday",
                exception.getMessage()
        );
    }

    @Test
    void badRequestShouldReturn400() {

        var exception =
                new BadRequestException(
                        "Invalid date range"
                );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatus()
        );

        assertEquals(
                "Invalid date range",
                exception.getMessage()
        );
    }

    @Test
    void badRequestShouldPreserveCause() {

        var cause =
                new IllegalArgumentException(
                        "Internal validation failure"
                );

        var exception =
                new BadRequestException(
                        "Invalid request",
                        cause
                );

        assertSame(cause, exception.getCause());
    }

    @Test
    void unauthorizedShouldReturn401() {

        var exception =
                new UnauthorizedException();

        assertEquals(
                HttpStatus.UNAUTHORIZED,
                exception.getStatus()
        );

        assertEquals(
                "Authentication is required",
                exception.getMessage()
        );
    }

    @Test
    void unauthorizedShouldSupportCustomMessage() {

        var exception =
                new UnauthorizedException(
                        "Invalid credentials"
                );

        assertEquals(
                "Invalid credentials",
                exception.getMessage()
        );
    }

    @Test
    void forbiddenShouldReturn403() {

        var exception =
                new ForbiddenException();

        assertEquals(
                HttpStatus.FORBIDDEN,
                exception.getStatus()
        );

        assertEquals(
                "You do not have permission to perform this operation",
                exception.getMessage()
        );
    }

    @Test
    void forbiddenShouldSupportCustomMessage() {

        var exception =
                new ForbiddenException(
                        "Batch access denied"
                );

        assertEquals(
                "Batch access denied",
                exception.getMessage()
        );
    }

    @Test
    void conflictShouldReturn409() {

        var exception =
                new ConflictException(
                        "Record already modified"
                );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatus()
        );

        assertEquals(
                "Record already modified",
                exception.getMessage()
        );
    }

    @Test
    void conflictShouldPreserveCause() {

        var cause =
                new RuntimeException(
                        "Concurrent modification"
                );

        var exception =
                new ConflictException(
                        "Record conflict",
                        cause
                );

        assertSame(cause, exception.getCause());
    }

    @Test
    void applicationExceptionShouldRejectNullMessage() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new BadRequestException(null)
        );
    }

    @Test
    void applicationExceptionShouldRejectEmptyMessage() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new BadRequestException("")
        );
    }

    @Test
    void applicationExceptionShouldRejectBlankMessage() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new ConflictException("   ")
        );
    }

    @Test
    void applicationExceptionShouldRejectNullStatus() {

        assertThrows(
                NullPointerException.class,
                () -> new ApplicationException(
                        null,
                        "Test error"
                ) {}
        );
    }

    @Test
    void applicationExceptionShouldRejectSuccessStatus() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new ApplicationException(
                        HttpStatus.OK,
                        "Test error"
                ) {}
        );
    }

    @Test
    void applicationExceptionShouldRejectRedirectStatus() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new ApplicationException(
                        HttpStatus.FOUND,
                        "Test error"
                ) {}
        );
    }

    @Test
    void applicationExceptionShouldAcceptServerErrorStatus() {

        var exception =
                new ApplicationException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Test error"
                ) {};

        assertEquals(
                HttpStatus.INTERNAL_SERVER_ERROR,
                exception.getStatus()
        );
    }

    @Test
    void customExceptionsShouldExtendApplicationException() {

        ApplicationException[] exceptions = {
                new ResourceNotFoundException("Not found"),
                new DuplicateResourceException("Duplicate"),
                new BusinessRuleException("Business rule"),
                new BadRequestException("Bad request"),
                new UnauthorizedException(),
                new ForbiddenException(),
                new ConflictException("Conflict")
        };

        for (ApplicationException exception : exceptions) {

            assertInstanceOf(
                    RuntimeException.class,
                    exception
            );

            assertTrue(
                    exception.getStatus().isError()
            );

            assertNotNull(exception.getMessage());

            assertFalse(
                    exception.getMessage().isBlank()
            );
        }
    }
}
