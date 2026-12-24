package com.calibo.attendance.report.controller;

import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.report.dto.AttendanceTrendResponse;
import com.calibo.attendance.report.dto.AttendancePeriodTrendResponse;
import com.calibo.attendance.report.service.AttendanceAnalyticsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports/analytics")
public class AttendanceAnalyticsController {
    private final AttendanceAnalyticsService analytics;

    public AttendanceAnalyticsController(AttendanceAnalyticsService analytics) {
        this.analytics = analytics;
    }

    @GetMapping("/trend")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER','LEARNER')")
    public ApiResponse<AttendanceTrendResponse> trend(
            @RequestParam(defaultValue = "3") int months) {
        return ApiResponse.success("Attendance trend retrieved successfully", analytics.trend(months));
    }
    @GetMapping("/period-trend")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER','LEARNER')")
    public ApiResponse<AttendancePeriodTrendResponse> periodTrend(
            @RequestParam(defaultValue = "daily") String period) {
        return ApiResponse.success("Attendance trend retrieved successfully", analytics.periodTrend(period));
    }
}
