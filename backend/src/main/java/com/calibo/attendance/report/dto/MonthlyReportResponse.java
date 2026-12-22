package com.calibo.attendance.report.dto;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.common.dto.PageResponse;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;

public record MonthlyReportResponse(
        YearMonth month,
        Long batchId,
        String batchName,
        long totalLearners,
        long totalBatches,
        AttendanceSummaryResponse summary,
        PageResponse<LearnerReportRow> learners,
        Instant generatedAt,
        List<ReportPeriod> assignmentPeriods,
        BigDecimal averageLearnerAttendance) {

    public MonthlyReportResponse(
            YearMonth month,
            Long batchId,
            String batchName,
            long totalLearners,
            long totalBatches,
            AttendanceSummaryResponse summary,
            PageResponse<LearnerReportRow> learners,
            Instant generatedAt,
            List<ReportPeriod> assignmentPeriods) {

        this(month, batchId, batchName,
                totalLearners, totalBatches,
                summary, learners, generatedAt,
                assignmentPeriods, null);
    }

    public MonthlyReportResponse(
            YearMonth month,
            Long batchId,
            String batchName,
            long totalLearners,
            long totalBatches,
            AttendanceSummaryResponse summary,
            PageResponse<LearnerReportRow> learners,
            Instant generatedAt) {

        this(month, batchId, batchName,
                totalLearners, totalBatches,
                summary, learners, generatedAt,
                List.of(), null);
    }
}