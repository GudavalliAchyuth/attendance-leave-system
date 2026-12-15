package com.calibo.attendance.trainer.dto;

import com.calibo.attendance.batch.dto.BatchSummaryResponse;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TrainerBatchOverviewResponse(

        BatchSummaryResponse batch,

        LocalDate attendanceDate,

        long totalLearners,

        long presentCount,

        long absentCount,

        long lateCount,

        long onLeaveCount,

        long pendingCount,

        long halfDayLeaveCount,

        boolean workingDay,

        boolean holiday,

        boolean attendanceCompleted,

        boolean markingAllowed,

        BigDecimal attendancePercentage

) {
}