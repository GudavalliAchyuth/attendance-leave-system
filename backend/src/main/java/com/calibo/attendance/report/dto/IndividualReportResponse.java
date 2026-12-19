package com.calibo.attendance.report.dto;

import com.calibo.attendance.attendance.dto.AttendanceResponse;
import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.common.dto.PageResponse;
import com.calibo.attendance.learner.dto.LearnerSummaryResponse;
import com.calibo.attendance.leave.dto.LeaveSummaryResponse;

import com.calibo.attendance.leave.dto.LeaveHistoryRow;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record IndividualReportResponse(

        LearnerSummaryResponse learner,

        LocalDate fromDate,

        LocalDate toDate,

        AttendanceSummaryResponse attendanceSummary,

        LeaveSummaryResponse leaveSummary,

        List<LeaveHistoryRow> leaveHistory,

        List<LearnerReportRow> batchBreakdown,

        PageResponse<AttendanceResponse> attendanceRecords,

        Instant generatedAt

) {

    public IndividualReportResponse(LearnerSummaryResponse learner, LocalDate fromDate,
            LocalDate toDate, AttendanceSummaryResponse attendanceSummary,
            LeaveSummaryResponse leaveSummary, List<LearnerReportRow> batchBreakdown,
            PageResponse<AttendanceResponse> attendanceRecords, Instant generatedAt) {
        this(learner, fromDate, toDate, attendanceSummary, leaveSummary, List.of(),
                batchBreakdown, attendanceRecords, generatedAt);
    }

    public IndividualReportResponse {
        leaveHistory = leaveHistory == null ? List.of() : List.copyOf(leaveHistory);

        batchBreakdown = batchBreakdown == null
                ? List.of()
                : List.copyOf(batchBreakdown);
    }
}