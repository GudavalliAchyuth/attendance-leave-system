package com.calibo.attendance.report.dto;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.common.dto.PageResponse;

import java.time.Instant;
import java.time.YearMonth;

public record MonthlyReportResponse(

        YearMonth month,

        Long batchId,

        String batchName,

        long totalLearners,

        long totalBatches,

        AttendanceSummaryResponse summary,

        PageResponse<LearnerReportRow> learners,

        Instant generatedAt,
        java.util.List<ReportPeriod> assignmentPeriods
) {
    public MonthlyReportResponse(YearMonth month, Long batchId, String batchName,
            long totalLearners, long totalBatches, AttendanceSummaryResponse summary,
            PageResponse<LearnerReportRow> learners, Instant generatedAt) {
        this(month, batchId, batchName, totalLearners, totalBatches, summary, learners,
                generatedAt, java.util.List.of());
    }
}
