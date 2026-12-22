package com.calibo.attendance.integration;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.attendance.service.AttendanceCalculationService;
import com.calibo.attendance.attendance.service.AttendanceCalculationService.DayAttendance;
import com.calibo.attendance.attendance.service.AttendanceRisk;
import java.math.BigDecimal;
import java.util.*;
import org.junit.jupiter.api.Test;
import static com.calibo.attendance.common.enums.AttendanceStatus.*;
import static java.math.BigDecimal.*;
import static org.junit.jupiter.api.Assertions.*;

class AttendancePolicyTest {
    private final AttendanceCalculationService calculator = new AttendanceCalculationService();

    @Test void brdExample() {
        List<DayAttendance> days = new ArrayList<>();
        days.addAll(Collections.nCopies(16, new DayAttendance(PRESENT, ZERO)));
        days.addAll(Collections.nCopies(2, new DayAttendance(LATE, ZERO)));
        days.addAll(Collections.nCopies(2, new DayAttendance(ABSENT, ZERO)));
        days.addAll(Collections.nCopies(2, new DayAttendance(ON_LEAVE, ONE)));
        var result = calculator.calculate(days);
        assertEquals(22, result.totalWorkingDays());
        assertEquals(valueOf(20), result.countableWorkingDays());
        assertEquals(valueOf(18), result.attendedDays());
        assertEquals(new BigDecimal("90.00"), result.attendancePercentage());
    }

    @Test void halfDaysAndPending() {
        var half = new BigDecimal("0.5");
        var result = calculator.calculate(List.of(new DayAttendance(LATE, half),
                new DayAttendance(ABSENT, half), new DayAttendance(PENDING, ZERO)));
        assertEquals(half, result.attendedDays());
        assertEquals(half, result.absentDays());
        assertEquals(ONE, result.pendingDays());
        assertEquals(new BigDecimal("50.00"), result.attendancePercentage());
        assertNull(calculator.calculate(List.of(new DayAttendance(PENDING, ZERO),
                new DayAttendance(ON_LEAVE, ONE))).attendancePercentage());
    }

    @Test void changeTargetWithoutChangingRate() {
        var summary = new AttendanceSummaryResponse(null, null, 4, 0, 0, 3, 1, 0, 0, 0, 0,
                ZERO, valueOf(4), valueOf(3), ONE, ZERO, new BigDecimal("75.00"), true);
        assertNull(AttendanceRisk.of(summary, 60));
        assertEquals("AT_RISK", AttendanceRisk.of(summary).level());
        var risk = AttendanceRisk.of(summary, 80);
        assertEquals("LOW", risk.level());
        assertEquals(1, risk.recoveryDays());
        assertTrue(risk.message().contains("80%"));
        assertEquals(new BigDecimal("75.00"), risk.rate());
        assertThrows(IllegalArgumentException.class, () -> AttendanceRisk.of(summary, 0));
        assertThrows(IllegalArgumentException.class, () -> AttendanceRisk.of(summary, 100));
    }
}
