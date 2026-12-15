package com.calibo.attendance.validation;

import com.calibo.attendance.common.enums.AttendanceStatus;
import com.calibo.attendance.common.validation.validator.*;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CustomValidatorTest {

    private final PasswordValidator passwordValidator =
            new PasswordValidator();

    private final WorkingDaysValidator workingDaysValidator =
            new WorkingDaysValidator();

    private final AttendanceStatusValidator statusValidator =
            new AttendanceStatusValidator();

    private final TimezoneValidator timezoneValidator =
            new TimezoneValidator();

    @Test
    void acceptsValidPassword() {

        assertTrue(passwordValidator.isValid(
                "ExamplePassword123", null
        ));
    }

    @Test
    void rejectsShortPassword() {

        assertFalse(passwordValidator.isValid(
                "abc123", null
        ));
    }

    @Test
    void acceptsMinimumLengthPassword() {

        assertTrue(passwordValidator.isValid(
                "a".repeat(12), null
        ));
    }

    @Test
    void acceptsExactly72Bytes() {

        assertTrue(passwordValidator.isValid(
                "a".repeat(72), null
        ));
    }

    @Test
    void rejectsPasswordAbove72Bytes() {

        assertFalse(passwordValidator.isValid(
                "a".repeat(73), null
        ));
    }

    @Test
    void acceptsUnicodeWithinByteLimit() {

        assertTrue(passwordValidator.isValid(
                "\uD83D\uDE00".repeat(18), null
        ));
    }

    @Test
    void rejectsUnicodeAboveByteLimit() {

        assertFalse(passwordValidator.isValid(
                "\uD83D\uDE00".repeat(19), null
        ));
    }

    @Test
    void rejectsBlankPassword() {

        assertFalse(passwordValidator.isValid(
                " ".repeat(12), null
        ));
    }

    @Test
    void rejectsEmptyPassword() {

        assertFalse(passwordValidator.isValid(
                "", null
        ));
    }

    @Test
    void rejectsNullCharacterInPassword() {

        assertFalse(passwordValidator.isValid(
                "ExamplePassword\0", null
        ));
    }

    @Test
    void rejectsMalformedUnicodePassword() {

        assertFalse(passwordValidator.isValid(
                "ExamplePassword\uD800", null
        ));
    }

    @Test
    void acceptsNullForSeparateRequiredValidation() {

        assertTrue(passwordValidator.isValid(
                null, null
        ));
    }

    @Test
    void acceptsPasswordContainingSpaces() {

        assertTrue(passwordValidator.isValid(
                "My Secure Password", null
        ));
    }

    @Test
    void acceptsValidWorkingDays() {

        assertTrue(workingDaysValidator.isValid(
                List.of(1, 2, 3, 4, 5), null
        ));
    }

    @Test
    void acceptsSingleWorkingDay() {

        assertTrue(workingDaysValidator.isValid(
                List.of(1), null
        ));
    }

    @Test
    void acceptsAllSevenWorkingDays() {

        assertTrue(workingDaysValidator.isValid(
                List.of(1, 2, 3, 4, 5, 6, 7), null
        ));
    }

    @Test
    void rejectsDuplicateWorkingDays() {

        assertFalse(workingDaysValidator.isValid(
                List.of(1, 2, 2), null
        ));
    }

    @Test
    void rejectsWorkingDayBelowRange() {

        assertFalse(workingDaysValidator.isValid(
                List.of(0, 1, 2), null
        ));
    }

    @Test
    void rejectsWorkingDayAboveRange() {

        assertFalse(workingDaysValidator.isValid(
                List.of(1, 8), null
        ));
    }

    @Test
    void rejectsEmptyWorkingDays() {

        assertFalse(workingDaysValidator.isValid(
                List.of(), null
        ));
    }

    @Test
    void rejectsMoreThanSevenWorkingDays() {

        assertFalse(workingDaysValidator.isValid(
                List.of(1, 2, 3, 4, 5, 6, 7, 8), null
        ));
    }

    @Test
    void rejectsNullWorkingDayEntry() {

        assertFalse(workingDaysValidator.isValid(
                Arrays.asList(1, null, 3), null
        ));
    }

    @Test
    void rejectsNonIntegerWorkingDay() {

        assertFalse(workingDaysValidator.isValid(
                List.of("Monday"), null
        ));
    }

    @Test
    void acceptsOptionalNullWorkingDays() {

        assertTrue(workingDaysValidator.isValid(
                null, null
        ));
    }

    @Test
    void acceptsPresentStatus() {

        assertTrue(statusValidator.isValid(
                AttendanceStatus.PRESENT, null
        ));
    }

    @Test
    void acceptsAbsentStatus() {

        assertTrue(statusValidator.isValid(
                AttendanceStatus.ABSENT, null
        ));
    }

    @Test
    void acceptsLateStatus() {

        assertTrue(statusValidator.isValid(
                AttendanceStatus.LATE, null
        ));
    }

    @Test
    void rejectsOnLeaveStatus() {

        assertFalse(statusValidator.isValid(
                AttendanceStatus.ON_LEAVE, null
        ));
    }

    @Test
    void rejectsPendingStatus() {

        assertFalse(statusValidator.isValid(
                AttendanceStatus.PENDING, null
        ));
    }

    @Test
    void acceptsNullStatusForRequiredValidation() {

        assertTrue(statusValidator.isValid(
                null, null
        ));
    }

    @Test
    void acceptsIndianTimezone() {

        assertTrue(timezoneValidator.isValid(
                "Asia/Kolkata", null
        ));
    }

    @Test
    void acceptsUtcTimezone() {

        assertTrue(timezoneValidator.isValid(
                "UTC", null
        ));
    }

    @Test
    void rejectsInvalidTimezone() {

        assertFalse(timezoneValidator.isValid(
                "Invalid/Timezone", null
        ));
    }

    @Test
    void rejectsBlankTimezone() {

        assertFalse(timezoneValidator.isValid(
                "", null
        ));
    }

    @Test
    void acceptsOptionalNullTimezone() {

        assertTrue(timezoneValidator.isValid(
                null, null
        ));
    }
}