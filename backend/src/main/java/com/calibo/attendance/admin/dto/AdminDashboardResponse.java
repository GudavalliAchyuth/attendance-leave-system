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

        Instant generatedAt

) {

    public AdminDashboardResponse {

        recentLeaveApplications =
                recentLeaveApplications == null
                        ? List.of()
                        : List.copyOf(recentLeaveApplications);
    }
}