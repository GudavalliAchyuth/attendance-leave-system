package com.calibo.attendance.learner.dto;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;

import java.time.YearMonth;
import java.util.List;

public record LearnerCalendarResponse(

        Long learnerId,

        YearMonth month,

        AttendanceSummaryResponse summary,

        List<LearnerCalendarDayResponse> days

) {

    public LearnerCalendarResponse {

        days = days == null
                ? List.of()
                : List.copyOf(days);
    }
}