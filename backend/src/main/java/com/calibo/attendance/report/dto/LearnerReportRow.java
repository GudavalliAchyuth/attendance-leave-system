package com.calibo.attendance.report.dto;

import com.calibo.attendance.learner.dto.LearnerSummaryResponse;
import com.calibo.attendance.batch.dto.BatchSummaryResponse;

import java.math.BigDecimal;

public record LearnerReportRow(

        LearnerSummaryResponse learner,

        BatchSummaryResponse batch,

        long workingDays,

        long presentDays,

        long absentDays,

        long lateDays,

        long pendingDays,

        long fullDayLeaveDays,

        long halfDayLeaveDays,

        BigDecimal approvedLeaveDays,

        BigDecimal eligibleAttendanceDays,

        BigDecimal attendedDays,

        BigDecimal attendancePercentage,

        boolean calculationComplete

) {
}