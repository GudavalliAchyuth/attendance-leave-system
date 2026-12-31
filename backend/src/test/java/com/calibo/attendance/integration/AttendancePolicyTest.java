package com.calibo.attendance.integration;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.attendance.service.AttendanceCalculationService;
import com.calibo.attendance.attendance.service.AttendanceCalculationPolicy;
import static com.calibo.attendance.attendance.service.AttendanceCalculationPolicy.ApprovedLeaveTreatment.*;
import com.calibo.attendance.attendance.service.AttendanceCalculationService.DayAttendance;
import com.calibo.attendance.attendance.service.AttendanceRisk;

import java.math.BigDecimal;
import java.util.*;

import org.junit.jupiter.api.Test;

import static com.calibo.attendance.common.enums.AttendanceStatus.*;
import static java.math.BigDecimal.*;
import static org.junit.jupiter.api.Assertions.*;

class AttendancePolicyTest {

    private final AttendanceCalculationService calculator =
            new AttendanceCalculationService();

    @Test
    void brdExample() {

        List<DayAttendance> days = new ArrayList<>();

        days.addAll(Collections.nCopies(
                16, new DayAttendance(PRESENT, ZERO)));

        days.addAll(Collections.nCopies(
                2, new DayAttendance(LATE, ZERO)));

        days.addAll(Collections.nCopies(
                2, new DayAttendance(ABSENT, ZERO)));

        days.addAll(Collections.nCopies(
                2, new DayAttendance(ON_LEAVE, ONE)));

        var result = calculator.calculate(days);

        assertEquals(22, result.totalWorkingDays());

        assertEquals(
                valueOf(20),
                result.countableWorkingDays());

        assertEquals(
                valueOf(18),
                result.attendedDays());

        assertEquals(
                new BigDecimal("90.00"),
                result.attendancePercentage());
    }

    @Test
    void halfDaysAndPending() {

        var half = new BigDecimal("0.5");

        var result = calculator.calculate(List.of(
                new DayAttendance(LATE, half),
                new DayAttendance(ABSENT, half),
                new DayAttendance(PENDING, ZERO)));

        assertEquals(half, result.attendedDays());

        assertEquals(half, result.absentDays());

        assertEquals(ONE, result.pendingDays());

        assertEquals(
                new BigDecimal("50.00"),
                result.attendancePercentage());

        assertNull(
                calculator.calculate(List.of(
                        new DayAttendance(PENDING, ZERO),
                        new DayAttendance(ON_LEAVE, ONE)))
                        .attendancePercentage());
    }

    @Test
    void changeTargetWithoutChangingRate() {

        var summary = new AttendanceSummaryResponse(
                null, null,
                4, 0, 0, 3, 1, 0, 0, 0, 0,
                ZERO,
                valueOf(4),
                valueOf(3),
                ONE,
                ZERO,
                new BigDecimal("75.00"),
                true);

        assertNull(AttendanceRisk.of(summary, 60));

        assertEquals(
                "AT_RISK",
                AttendanceRisk.of(summary).level());

        var risk = AttendanceRisk.of(summary, 80);

        assertEquals("LOW", risk.level());

        assertEquals(1, risk.recoveryDays());

        assertTrue(risk.message().contains("80%"));

        assertEquals(
                new BigDecimal("75.00"),
                risk.rate());

        assertThrows(
                IllegalArgumentException.class,
                () -> AttendanceRisk.of(summary, 0));

        assertThrows(
                IllegalArgumentException.class,
                () -> AttendanceRisk.of(summary, 100));
    }

    @Test
    void averageLearnerAttendance() {

        var percentages = List.of(
                new BigDecimal("100.00"),
                new BigDecimal("0.00"));

        assertEquals(
                new BigDecimal("50.00"),
                calculator.calculateAverageAttendance(
                        percentages));

        assertEquals(
                new BigDecimal("10.00"),
                calculator.calculatePercentage(
                        ONE, TEN));
    }

    @Test
    void averageExcludesUnavailableAttendance() {

        var percentages = Arrays.asList(
                new BigDecimal("80.00"),
                null,
                new BigDecimal("100.00"));

        assertEquals(
                new BigDecimal("90.00"),
                calculator.calculateAverageAttendance(
                        percentages));

        assertNull(
                calculator.calculateAverageAttendance(
                        Collections.emptyList()));
    }

    @Test
    void averageRejectsInvalidPercentages() {

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculateAverageAttendance(
                        List.of(new BigDecimal("101"))));

        assertThrows(
                IllegalArgumentException.class,
                () -> calculator.calculateAverageAttendance(
                        List.of(new BigDecimal("-1"))));
    }

    @Test
    void configurableRulesKeepOriginalMarksAndChangeOnlyCredit() {
        var days = new ArrayList<DayAttendance>();
        days.addAll(Collections.nCopies(16, new DayAttendance(PRESENT, ZERO)));
        days.addAll(Collections.nCopies(2, new DayAttendance(LATE, ZERO)));
        days.addAll(Collections.nCopies(2, new DayAttendance(ABSENT, ZERO)));
        days.addAll(Collections.nCopies(2, new DayAttendance(ON_LEAVE, ONE)));
        var custom = calculator.calculate(days, new AttendanceCalculationPolicy(50, true, EXCLUDED));
        assertEquals(new BigDecimal("85.00"), custom.attendancePercentage());
        assertEquals(2, custom.lateCount());
        assertEquals(2, custom.absentCount());
        assertEquals(2, custom.fullDayLeaveCount());
        assertEquals(new BigDecimal("90.00"), calculator.calculate(days).attendancePercentage());
        assertEquals(new BigDecimal("94.44"), calculator.calculate(days,
                new AttendanceCalculationPolicy(50, false, EXCLUDED)).attendancePercentage());
        assertEquals(new BigDecimal("77.27"), calculator.calculate(days,
                new AttendanceCalculationPolicy(50, true, COUNT_AS_ABSENT)).attendancePercentage());
        assertEquals(new BigDecimal("86.36"), calculator.calculate(days,
                new AttendanceCalculationPolicy(50, true, COUNT_AS_PRESENT)).attendancePercentage());
    }

    @Test
    void partialLeaveAndPendingAreNotDoubleCounted() {
        var half = new BigDecimal("0.5");
        var days = List.of(new DayAttendance(LATE, half),
                new DayAttendance(PENDING, half), new DayAttendance(ON_LEAVE, ONE));
        var result = calculator.calculate(days,
                new AttendanceCalculationPolicy(50, true, COUNT_AS_PRESENT));
        assertEquals(0, result.attendedDays().compareTo(new BigDecimal("2.25")));
        assertEquals(0, result.countableWorkingDays().compareTo(new BigDecimal("2.5")));
        assertEquals(0, result.pendingDays().compareTo(half));
        assertEquals(1, result.pendingCount());
        assertEquals(new BigDecimal("90.00"), result.attendancePercentage());
        assertEquals(0, result.absentDays().add(result.attendedDays()).compareTo(result.countableWorkingDays()));
    }

    @Test
    void allExcludedDaysHaveNoPercentage() {
        var result = calculator.calculate(List.of(new DayAttendance(ABSENT, ZERO),
                new DayAttendance(ON_LEAVE, ONE), new DayAttendance(PENDING, ZERO)),
                new AttendanceCalculationPolicy(0, false, EXCLUDED));
        assertNull(result.attendancePercentage());
        assertEquals(1, result.absentCount());
        assertEquals(1, result.pendingCount());
    }

    @Test
    void rejectsInvalidOrIncompleteCalculationRules() {
        assertThrows(IllegalArgumentException.class, () -> new AttendanceCalculationPolicy(-1, true, EXCLUDED));
        assertThrows(IllegalArgumentException.class, () -> new AttendanceCalculationPolicy(101, true, EXCLUDED));
        assertThrows(IllegalArgumentException.class, () -> AttendanceCalculationPolicy.fromValue(Map.of(
                "lateCreditPercent", 10.5, "countAbsence", true, "approvedLeaveTreatment", "EXCLUDED")));
        assertThrows(IllegalArgumentException.class, () -> AttendanceCalculationPolicy.fromValue(Map.of(
                "lateCreditPercent", 50, "countAbsence", "true", "approvedLeaveTreatment", "EXCLUDED")));
        assertThrows(IllegalArgumentException.class, () -> AttendanceCalculationPolicy.fromValue(Map.of(
                "lateCreditPercent", 50, "countAbsence", true, "approvedLeaveTreatment", "BAD")));
        assertThrows(IllegalArgumentException.class, () -> AttendanceCalculationPolicy.fromValue(Map.of(
                "lateCreditPercent", 50)));
        assertEquals(AttendanceCalculationPolicy.BRD_DEFAULT,
                AttendanceCalculationPolicy.fromValue(AttendanceCalculationPolicy.BRD_DEFAULT.toValue()));
    }

    @Test
    void absenceExcludedByPolicyDoesNotProduceFalseEarlyWarning() {
        var summary = new AttendanceSummaryResponse(null, null, 4, 0, 0, 3, 1, 0, 0, 0, 0,
                ZERO, valueOf(4), valueOf(3), ONE, ZERO, new BigDecimal("75.00"), true);
        assertNotNull(AttendanceRisk.of(summary, 75, true));
        assertNull(AttendanceRisk.of(summary, 75, false));
        assertEquals(new BigDecimal("75.00"), AttendanceRisk.of(summary, 80, false).afterAbsence());
    }
}