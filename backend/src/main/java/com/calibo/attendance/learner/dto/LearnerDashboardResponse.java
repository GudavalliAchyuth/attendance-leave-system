package com.calibo.attendance.learner.dto;

import com.calibo.attendance.attendance.dto.AttendanceResponse;
import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.batch.dto.BatchSummaryResponse;
import com.calibo.attendance.leave.dto.LeaveResponse;
import com.calibo.attendance.leave.dto.LeaveBalanceResponse;
import com.calibo.attendance.notification.dto.NotificationSummaryResponse;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record LearnerDashboardResponse(

        LearnerSummaryResponse learner,

        BatchSummaryResponse currentBatch,

        LocalDate dashboardDate,

        AttendanceResponse todayAttendance,

        AttendanceSummaryResponse attendanceSummary,

        LeaveBalanceResponse leaveBalance,

        NotificationSummaryResponse notificationSummary,

        long pendingLeaveApplications,

        List<LeaveResponse> recentLeaveApplications,

        List<AttendanceResponse> recentAttendance,

        Instant generatedAt

) {

    public LearnerDashboardResponse {

        recentLeaveApplications =
                recentLeaveApplications == null
                        ? List.of()
                        : List.copyOf(recentLeaveApplications);

        recentAttendance = recentAttendance == null
                ? List.of()
                : List.copyOf(recentAttendance);
    }
}