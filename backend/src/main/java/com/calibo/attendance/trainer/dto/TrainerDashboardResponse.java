package com.calibo.attendance.trainer.dto;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.notification.dto.NotificationSummaryResponse;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record TrainerDashboardResponse(

        TrainerSummaryResponse trainer,

        LocalDate dashboardDate,

        long assignedBatchCount,

        long assignedLearnerCount,

        long completedAttendanceBatches,

        long pendingAttendanceBatches,

        long pendingLeaveApplications,

        boolean leaveApprovalEnabled,

        AttendanceSummaryResponse attendanceSummary,

        NotificationSummaryResponse notificationSummary,

        List<TrainerBatchOverviewResponse> batches,

        Instant generatedAt

) {

    public TrainerDashboardResponse {

        batches = batches == null
                ? List.of()
                : List.copyOf(batches);
    }
}