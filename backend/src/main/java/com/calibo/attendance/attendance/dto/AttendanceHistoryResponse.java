package com.calibo.attendance.attendance.dto;

import com.calibo.attendance.common.dto.PageResponse;
import com.calibo.attendance.learner.dto.LearnerSummaryResponse;

import java.time.LocalDate;

public record AttendanceHistoryResponse(

        LearnerSummaryResponse learner,

        LocalDate fromDate,

        LocalDate toDate,

        AttendanceSummaryResponse summary,

        PageResponse<AttendanceResponse> records

) {
}