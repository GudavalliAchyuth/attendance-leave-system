package com.calibo.attendance.attendance.service;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.attendance.service.AttendanceCalculationService.DayAttendance;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.Map;
import static com.calibo.attendance.common.enums.AttendanceStatus.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.junit.jupiter.api.Test;

class DailyAttendanceEmailTest {
    @Test void distinguishesLeaveAndMissingAttendance() {
        assertEquals("Present", DailyAttendanceEmail.status(new DayAttendance(PRESENT, BigDecimal.ZERO)));
        assertEquals("Absent", DailyAttendanceEmail.status(new DayAttendance(ABSENT, BigDecimal.ZERO)));
        assertEquals("Late", DailyAttendanceEmail.status(new DayAttendance(LATE, BigDecimal.ZERO)));
        assertEquals("Approved leave", DailyAttendanceEmail.status(new DayAttendance(ON_LEAVE, BigDecimal.ONE)));
        assertEquals("Approved half-day leave. Remaining half: Late",
                DailyAttendanceEmail.status(new DayAttendance(LATE, new BigDecimal("0.5"))));
        assertTrue(DailyAttendanceEmail.status(new DayAttendance(PENDING, BigDecimal.ZERO)).startsWith("Pending"));
    }

    @Test void monthlyRateIncludesProvisionalWarningAndDoesNotTurnNullIntoZero() {
        var summary = mock(AttendanceSummaryResponse.class);
        var day = LocalDate.of(2027, 1, 1);
        when(summary.pendingDays()).thenReturn(5L);
        when(summary.attendancePercentage()).thenReturn(new BigDecimal("100.00"), (BigDecimal) null);
        String body = DailyAttendanceEmail.message(day, Map.of("B1", "Late", "B2", "Pending"), summary);
        assertTrue(body.contains("1 January 2027") && body.contains("100.00%") && body.contains("may change"));
        assertTrue(body.contains("B1") && body.contains("B2"));
        assertTrue(DailyAttendanceEmail.message(day, Map.of("B2", "Pending"), summary).contains("Not available"));
    }
}
