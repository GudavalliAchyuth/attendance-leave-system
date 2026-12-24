package com.calibo.attendance.report.dto;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import java.time.LocalDate;
import java.util.List;

public record AttendancePeriodTrendResponse(String period, int warningTarget, List<Point> points) {
    public record Point(LocalDate fromDate, LocalDate toDate, AttendanceSummaryResponse summary) {}
}
