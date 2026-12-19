
package com.calibo.attendance.learner.controller;

import com.calibo.attendance.common.dto.ApiResponse;

import com.calibo.attendance.attendance.dto.AttendanceHistoryResponse;

import com.calibo.attendance.learner.dto.LearnerDashboardResponse;
import com.calibo.attendance.learner.dto.LearnerCalendarResponse;

import com.calibo.attendance.learner.service.LearnerDashboardService;
import com.calibo.attendance.learner.service.LearnerCalendarService;
import com.calibo.attendance.learner.service.LearnerAttendanceHistoryService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;

@RestController
@RequestMapping("/api/dashboard/learner")
@PreAuthorize("hasRole('LEARNER')")
public class LearnerDashboardController {

    private final LearnerDashboardService dashboardService;
    private final LearnerCalendarService calendarService;
    private final LearnerAttendanceHistoryService historyService;

    public LearnerDashboardController(
            LearnerDashboardService dashboardService,
            LearnerCalendarService calendarService,
            LearnerAttendanceHistoryService historyService) {

        this.dashboardService = dashboardService;
        this.calendarService = calendarService;
        this.historyService = historyService;
    }

    @GetMapping
    public ApiResponse<LearnerDashboardResponse> getDashboard() {

        return ApiResponse.success(
                "Learner dashboard retrieved successfully",
                dashboardService.getDashboard());
    }

    @GetMapping("/calendar")
    public ApiResponse<LearnerCalendarResponse> getCalendar(

            @RequestParam(required = false)
            @DateTimeFormat(pattern = "uuuu-MM")
            YearMonth month) {

        return ApiResponse.success(
                "Attendance calendar retrieved successfully",
                calendarService.getOwnCalendar(month));
    }

    @GetMapping("/history")
    public ApiResponse<AttendanceHistoryResponse> getHistory(

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size) {

        return ApiResponse.success(
                "Attendance history retrieved successfully",
                historyService.getOwnHistory(
                        fromDate,
                        toDate,
                        page,
                        size));
    }
}
