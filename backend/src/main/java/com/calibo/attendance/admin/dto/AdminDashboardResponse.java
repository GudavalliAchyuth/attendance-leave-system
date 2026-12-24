package com.calibo.attendance.admin.dto;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.leave.dto.LeaveSummaryResponse;
import com.calibo.attendance.leave.dto.LeaveResponse;
import com.calibo.attendance.notification.dto.NotificationSummaryResponse;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record AdminDashboardResponse(

        LocalDate dashboardDate,

        long totalUsers,

        long activeUsers,

        long inactiveUsers,

        long totalLearners,

        long activeLearners,

        long totalTrainers,

        long activeTrainers,

        long totalBatches,

        long activeBatches,

        long completedBatches,

        long inactiveBatches,

        long unassignedLearners,

        long unassignedTrainers,

        long todayEligibleLearners,

        long todayPresent,

        long todayAbsent,

        long todayLate,

        long todayOnLeave,

        long todayPending,

        long pendingLeaveApplications,

        AttendanceSummaryResponse attendanceSummary,

        LeaveSummaryResponse leaveSummary,

        NotificationSummaryResponse notificationSummary,

        List<LeaveResponse> recentLeaveApplications,

        Instant generatedAt,

        AttendanceSummaryResponse todayAttendanceSummary,

        List<AdminBatchOverviewResponse> batchOverviews,

        Integer warningTarget

) {

    public AdminDashboardResponse {

        recentLeaveApplications =
                recentLeaveApplications == null
                        ? List.of()
                        : List.copyOf(recentLeaveApplications);

        batchOverviews =
                batchOverviews == null
                        ? List.of()
                        : List.copyOf(batchOverviews);
    }

    // Preserve compatibility with existing constructor callers.

    public AdminDashboardResponse(
            LocalDate dashboardDate,
            long totalUsers,
            long activeUsers,
            long inactiveUsers,
            long totalLearners,
            long activeLearners,
            long totalTrainers,
            long activeTrainers,
            long totalBatches,
            long activeBatches,
            long completedBatches,
            long inactiveBatches,
            long unassignedLearners,
            long unassignedTrainers,
            long todayEligibleLearners,
            long todayPresent,
            long todayAbsent,
            long todayLate,
            long todayOnLeave,
            long todayPending,
            long pendingLeaveApplications,
            AttendanceSummaryResponse attendanceSummary,
            LeaveSummaryResponse leaveSummary,
            NotificationSummaryResponse notificationSummary,
            List<LeaveResponse> recentLeaveApplications,
            Instant generatedAt) {

        this(
                dashboardDate,
                totalUsers,
                activeUsers,
                inactiveUsers,
                totalLearners,
                activeLearners,
                totalTrainers,
                activeTrainers,
                totalBatches,
                activeBatches,
                completedBatches,
                inactiveBatches,
                unassignedLearners,
                unassignedTrainers,
                todayEligibleLearners,
                todayPresent,
                todayAbsent,
                todayLate,
                todayOnLeave,
                todayPending,
                pendingLeaveApplications,
                attendanceSummary,
                leaveSummary,
                notificationSummary,
                recentLeaveApplications,
                generatedAt,
                null,
                List.of(),
                null);
    }
}