
package com.calibo.attendance.admin.controller;

import com.calibo.attendance.admin.dto.AdminDashboardResponse;
import com.calibo.attendance.admin.service.AdminDashboardService;

import com.calibo.attendance.attendance.dto.DailyAttendanceResponse;
import com.calibo.attendance.attendance.service.DailyAttendanceService;

import com.calibo.attendance.common.dto.ApiResponse;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/dashboard/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {

    private final AdminDashboardService dashboardService;
    private final DailyAttendanceService dailyAttendanceService;

    public AdminDashboardController(
            AdminDashboardService dashboardService,
            DailyAttendanceService dailyAttendanceService) {

        this.dashboardService = dashboardService;
        this.dailyAttendanceService = dailyAttendanceService;
    }

    @GetMapping
    public ApiResponse<AdminDashboardResponse> getDashboard() {

        return ApiResponse.success(
                "Admin dashboard retrieved successfully",
                dashboardService.getDashboard());
    }

    @GetMapping("/batches/{batchId}/daily")
    public ApiResponse<DailyAttendanceResponse> getDailyOverview(

            @PathVariable Long batchId,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date) {

        return ApiResponse.success(
                "Daily attendance overview retrieved successfully",
                dailyAttendanceService.getDailyOverview(
                        batchId, date));
    }
}
