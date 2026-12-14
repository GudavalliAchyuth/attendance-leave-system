package com.calibo.attendance.common.validation;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ValidationUtilsTest {

    @Test
    void shouldAcceptNonNullValue() {

        assertEquals(
                "Test value",
                ValidationUtils.requireNonNull(
                        "Test value", "Value"
                )
        );
    }

    @Test
    void shouldRejectNullValue() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ValidationUtils.requireNonNull(
                        null, "Value"
                )
        );

        assertEquals(
                "Value is required",
                exception.getMessage()
        );
    }

    @Test
    void shouldAcceptNonBlankText() {

        assertEquals(
                "Test Learner",
                ValidationUtils.requireNonBlank(
                        "Test Learner", "Full name"
                )
        );
    }

    @Test
    void shouldRejectNullText() {

        assertThrows(
                IllegalArgumentException.class,
                () -> ValidationUtils.requireNonBlank(
                        null, "Full name"
                )
        );
    }

    @Test
    void shouldRejectEmptyText() {

        assertThrows(
                IllegalArgumentException.class,
                () -> ValidationUtils.requireNonBlank(
                        "", "Full name"
                )
        );
    }

    @Test
    void shouldRejectWhitespaceOnlyText() {

        assertThrows(
                IllegalArgumentException.class,
                () -> ValidationUtils.requireNonBlank(
                        "   \t\n", "Full name"
                )
        );
    }

    @Test
    void shouldAcceptPositiveIdentifier() {

        assertEquals(
                10L,
                ValidationUtils.requirePositiveId(
                        10L, "Learner ID"
                )
        );
    }

    @Test
    void shouldRejectNullIdentifier() {

        assertThrows(
                IllegalArgumentException.class,
                () -> ValidationUtils.requirePositiveId(
                        null, "Learner ID"
                )
        );
    }

    @Test
    void shouldRejectZeroIdentifier() {

        assertThrows(
                IllegalArgumentException.class,
                () -> ValidationUtils.requirePositiveId(
                        0L, "Learner ID"
                )
        );
    }

    @Test
    void shouldRejectNegativeIdentifier() {

        assertThrows(
                IllegalArgumentException.class,
                () -> ValidationUtils.requirePositiveId(
                        -1L, "Learner ID"
                )
        );
    }

    @Test
    void shouldAcceptValidDateRange() {

        LocalDate start = LocalDate.of(2026, 12, 14);
        LocalDate end = LocalDate.of(2026, 12, 16);

        assertDoesNotThrow(
                () -> ValidationUtils.requireDateRange(
                        start, end
                )
        );
    }

    @Test
    void shouldAcceptSameStartAndEndDate() {

        LocalDate date = LocalDate.of(2026, 12, 14);

        assertDoesNotThrow(
                () -> ValidationUtils.requireDateRange(
                        date, date
                )
        );
    }

    @Test
    void shouldRejectReversedDateRange() {

        LocalDate start = LocalDate.of(2026, 12, 16);
        LocalDate end = LocalDate.of(2026, 12, 14);

        assertThrows(
                IllegalArgumentException.class,
                () -> ValidationUtils.requireDateRange(
                        start, end
                )
        );
    }

    @Test
    void shouldRejectNullStartDate() {

        assertThrows(
                IllegalArgumentException.class,
                () -> ValidationUtils.requireDateRange(
                        null,
                        LocalDate.of(2026, 12, 14)
                )
        );
    }

    @Test
    void shouldRejectNullEndDate() {

        assertThrows(
                IllegalArgumentException.class,
                () -> ValidationUtils.requireDateRange(
                        LocalDate.of(2026, 12, 14),
                        null
                )
        );
    }

    @Test
    void shouldAcceptTextWithinMaximumLength() {

        assertEquals(
                "Calibo",
                ValidationUtils.requireMaxLength(
                        "Calibo", 10, "Name"
                )
        );
    }

    @Test
    void shouldAcceptTextAtMaximumLength() {

        assertEquals(
                "Calibo",
                ValidationUtils.requireMaxLength(
                        "Calibo", 6, "Name"
                )
        );
    }

    @Test
    void shouldRejectTextExceedingMaximumLength() {

        assertThrows(
                IllegalArgumentException.class,
                () -> ValidationUtils.requireMaxLength(
                        "Calibo", 5, "Name"
                )
        );
    }

    @Test
    void shouldAcceptNullOptionalText() {

        assertNull(
                ValidationUtils.requireMaxLength(
                        null, 100, "Remarks"
                )
        );
    }

    @Test
    void shouldRejectInvalidMaximumLength() {

        assertThrows(
                IllegalArgumentException.class,
                () -> ValidationUtils.requireMaxLength(
                        "Test", 0, "Name"
                )
        );
    }

    @Test
    void shouldCountUnicodeCodePointsCorrectly() {

        String text = "A\uD83D\uDE00B";

        assertEquals(
                text,
                ValidationUtils.requireMaxLength(
                        text, 3, "Text"
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> ValidationUtils.requireMaxLength(
                        text, 2, "Text"
                )
        );
    }

    @Test
    void shouldAcceptTrueCondition() {

        assertDoesNotThrow(
                () -> ValidationUtils.requireCondition(
                        true, "Condition failed"
                )
        );
    }

    @Test
    void shouldRejectFalseCondition() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> ValidationUtils.requireCondition(
                        false, "Condition failed"
                )
        );

        assertEquals(
                "Condition failed",
                exception.getMessage()
        );
    }
}