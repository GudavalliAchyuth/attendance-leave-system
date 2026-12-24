package com.calibo.attendance.report.dto;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import java.time.YearMonth;
import java.util.List;

public record AttendanceTrendResponse(int warningTarget, List<Point> points) {
    public record Point(YearMonth month, AttendanceSummaryResponse summary) {}
}
