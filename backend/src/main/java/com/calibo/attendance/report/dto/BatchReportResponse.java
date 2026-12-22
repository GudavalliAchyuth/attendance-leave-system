package com.calibo.attendance.report.dto;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.batch.dto.BatchSummaryResponse;
import com.calibo.attendance.common.dto.PageResponse;
import com.calibo.attendance.trainer.dto.TrainerSummaryResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record BatchReportResponse(

        BatchSummaryResponse batch,

        LocalDate fromDate,

        LocalDate toDate,

        long totalLearners,

        long currentlyActiveLearners,

        long learnersWithCompleteAttendance,

        long learnersWithPendingAttendance,

        AttendanceSummaryResponse summary,
        BigDecimal averageLearnerAttendance,

        List<TrainerSummaryResponse> trainers,

        PageResponse<LearnerReportRow> learners,

        Instant generatedAt

) {

    public BatchReportResponse {

        trainers = trainers == null
                ? List.of()
                : List.copyOf(trainers);
    }
}