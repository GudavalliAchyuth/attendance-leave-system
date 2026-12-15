package com.calibo.attendance.report.dto;

import com.calibo.attendance.attendance.dto.AttendanceResponse;
import com.calibo.attendance.common.dto.PageResponse;

import java.time.Instant;
import java.time.LocalDate;
import java.math.BigDecimal;

public record DailyReportResponse(

        LocalDate reportDate,

        Long batchId,

        String batchName,

        long totalEligibleLearners,

        long presentCount,

        long absentCount,

        long lateCount,

        long onLeaveCount,

        long pendingCount,

        long halfDayLeaveCount,

        BigDecimal attendancePercentage,

        boolean calculationComplete,

        PageResponse<AttendanceResponse> records,

        Instant generatedAt

) {
}