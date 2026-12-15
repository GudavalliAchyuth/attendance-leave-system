package com.calibo.attendance.validation;

import com.calibo.attendance.attendance.dto.*;
import com.calibo.attendance.leave.dto.*;
import com.calibo.attendance.common.enums.*;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class AttendanceLeaveDtoValidationTest {

    private static ValidatorFactory factory;

    private static Validator validator;

    private static final LocalDate DATE =
            LocalDate.of(2026, 12, 21);

    @BeforeAll
    static void setup() {

        factory = Validation.buildDefaultValidatorFactory();

        validator = factory.getValidator();
    }

    @AfterAll
    static void cleanup() {

        factory.close();
    }

    private void assertValid(Object request) {

        assertTrue(
                validator.validate(request).isEmpty()
        );
    }

    private void assertInvalid(Object request) {

        assertFalse(
                validator.validate(request).isEmpty()
        );
    }

    private AttendanceEntryRequest entry(Long learnerId) {

        return new AttendanceEntryRequest(
                learnerId,
                AttendanceStatus.PRESENT,
                null
        );
    }

    @Test
    void acceptsValidAttendanceEntry() {

        assertValid(entry(1L));
    }

    @Test
    void rejectsInvalidAttendanceLearnerId() {

        assertInvalid(entry(0L));
    }

    @Test
    void rejectsManualOnLeaveStatus() {

        assertInvalid(new AttendanceEntryRequest(
                1L,
                AttendanceStatus.ON_LEAVE,
                null
        ));
    }

    @Test
    void rejectsManualPendingStatus() {

        assertInvalid(new AttendanceEntryRequest(
                1L,
                AttendanceStatus.PENDING,
                null
        ));
    }

    @Test
    void rejectsMissingAttendanceStatus() {

        assertInvalid(new AttendanceEntryRequest(
                1L, null, null
        ));
    }

    @Test
    void rejectsOversizedAttendanceRemarks() {

        assertInvalid(new AttendanceEntryRequest(
                1L,
                AttendanceStatus.PRESENT,
                "a".repeat(1001)
        ));
    }

    @Test
    void acceptsValidBulkAttendance() {

        assertValid(new BulkAttendanceRequest(
                1L,
                DATE,
                List.of(entry(1L), entry(2L))
        ));
    }

    @Test
    void rejectsDuplicateLearnersInBulkAttendance() {

        assertInvalid(new BulkAttendanceRequest(
                1L,
                DATE,
                List.of(entry(1L), entry(1L))
        ));
    }

    @Test
    void rejectsEmptyBulkAttendance() {

        assertInvalid(new BulkAttendanceRequest(
                1L,
                DATE,
                List.of()
        ));
    }

    @Test
    void rejectsNullBulkAttendanceEntries() {

        assertInvalid(new BulkAttendanceRequest(
                1L,
                DATE,
                null
        ));
    }

    @Test
    void rejectsNullEntryInsideBulkAttendance() {

        assertInvalid(new BulkAttendanceRequest(
                1L,
                DATE,
                Arrays.asList(entry(1L), null)
        ));
    }

    @Test
    void validatesNestedBulkAttendanceEntries() {

        assertInvalid(new BulkAttendanceRequest(
                1L,
                DATE,
                List.of(entry(0L))
        ));
    }

    @Test
    void rejectsOversizedBulkAttendance() {

        List<AttendanceEntryRequest> entries =
                IntStream.rangeClosed(1, 1001)
                        .mapToObj(id -> entry((long) id))
                        .toList();

        assertInvalid(new BulkAttendanceRequest(
                1L,
                DATE,
                entries
        ));
    }

    @Test
    void acceptsValidAttendanceCorrection() {

        assertValid(new AttendanceCorrectionRequest(
                AttendanceStatus.LATE,
                "Learner arrived late",
                "Verified attendance",
                0L
        ));
    }

    @Test
    void rejectsCorrectionWithoutReason() {

        assertInvalid(new AttendanceCorrectionRequest(
                AttendanceStatus.PRESENT,
                null,
                "",
                0L
        ));
    }

    @Test
    void rejectsNegativeCorrectionVersion() {

        assertInvalid(new AttendanceCorrectionRequest(
                AttendanceStatus.PRESENT,
                null,
                "Verified",
                -1L
        ));
    }

    @Test
    void rejectsMissingCorrectionVersion() {

        assertInvalid(new AttendanceCorrectionRequest(
                AttendanceStatus.PRESENT,
                null,
                "Verified",
                null
        ));
    }

    @Test
    void rejectsCorrectionToOnLeave() {

        assertInvalid(new AttendanceCorrectionRequest(
                AttendanceStatus.ON_LEAVE,
                null,
                "Verified",
                0L
        ));
    }

    @Test
    void acceptsFullDayLeave() {

        assertValid(new CreateLeaveRequest(
                LeaveType.FULL_DAY,
                DATE,
                DATE.plusDays(2),
                "Personal reason",
                null
        ));
    }

    @Test
    void acceptsSingleDateHalfDayLeave() {

        assertValid(new CreateLeaveRequest(
                LeaveType.HALF_DAY,
                DATE,
                DATE,
                "Personal reason",
                null
        ));
    }

    @Test
    void rejectsMultipleDateHalfDayLeave() {

        assertInvalid(new CreateLeaveRequest(
                LeaveType.HALF_DAY,
                DATE,
                DATE.plusDays(1),
                "Personal reason",
                null
        ));
    }

    @Test
    void rejectsReversedLeaveDates() {

        assertInvalid(new CreateLeaveRequest(
                LeaveType.FULL_DAY,
                DATE.plusDays(1),
                DATE,
                "Personal reason",
                null
        ));
    }

    @Test
    void rejectsMissingLeaveType() {

        assertInvalid(new CreateLeaveRequest(
                null,
                DATE,
                DATE,
                "Personal reason",
                null
        ));
    }

    @Test
    void rejectsBlankLeaveReason() {

        assertInvalid(new CreateLeaveRequest(
                LeaveType.FULL_DAY,
                DATE,
                DATE,
                "",
                null
        ));
    }

    @Test
    void rejectsOversizedLeaveReason() {

        assertInvalid(new CreateLeaveRequest(
                LeaveType.FULL_DAY,
                DATE,
                DATE,
                "a".repeat(2001),
                null
        ));
    }

    @Test
    void rejectsOversizedDocumentKey() {

        assertInvalid(new CreateLeaveRequest(
                LeaveType.FULL_DAY,
                DATE,
                DATE,
                "Personal reason",
                "a".repeat(501)
        ));
    }

    @Test
    void acceptsLeaveApprovalWithoutRemarks() {

        assertValid(new LeaveDecisionRequest(
                LeaveDecision.APPROVED,
                null,
                0L
        ));
    }

    @Test
    void acceptsLeaveRejectionWithReason() {

        assertValid(new LeaveDecisionRequest(
                LeaveDecision.REJECTED,
                "Insufficient information",
                0L
        ));
    }

    @Test
    void rejectsLeaveRejectionWithoutReason() {

        assertInvalid(new LeaveDecisionRequest(
                LeaveDecision.REJECTED,
                null,
                0L
        ));
    }

    @Test
    void rejectsMissingLeaveDecision() {

        assertInvalid(new LeaveDecisionRequest(
                null,
                "Reviewed",
                0L
        ));
    }

    @Test
    void rejectsNegativeLeaveVersion() {

        assertInvalid(new LeaveDecisionRequest(
                LeaveDecision.APPROVED,
                null,
                -1L
        ));
    }
}