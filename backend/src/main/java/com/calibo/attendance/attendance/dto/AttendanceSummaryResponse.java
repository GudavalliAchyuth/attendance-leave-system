package com.calibo.attendance.attendance.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AttendanceSummaryResponse(

        LocalDate fromDate,

        LocalDate toDate,

        long workingDays,

        long holidayDays,

        long nonWorkingDays,

        long presentDays,

        long absentDays,

        long lateDays,

        long pendingDays,

        long fullDayLeaveDays,

        long halfDayLeaveDays,

        BigDecimal approvedLeaveDays,

        BigDecimal eligibleAttendanceDays,

        BigDecimal attendedDays,

        BigDecimal absentEquivalentDays,

        BigDecimal pendingEquivalentDays,

        BigDecimal attendancePercentage,

        boolean calculationComplete

) {
}