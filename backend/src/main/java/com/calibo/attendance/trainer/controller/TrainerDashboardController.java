
package com.calibo.attendance.trainer.controller;

import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.attendance.dto.DailyAttendanceResponse;
import com.calibo.attendance.attendance.service.DailyAttendanceService;
import com.calibo.attendance.trainer.dto.TrainerDashboardResponse;
import com.calibo.attendance.trainer.service.TrainerDashboardService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/dashboard/trainer")
@PreAuthorize("hasRole('TRAINER')")
public class TrainerDashboardController {

    private final TrainerDashboardService dashboardService;
    private final DailyAttendanceService dailyAttendanceService;

    public TrainerDashboardController(
            TrainerDashboardService dashboardService,
            DailyAttendanceService dailyAttendanceService) {

        this.dashboardService = dashboardService;
        this.dailyAttendanceService = dailyAttendanceService;
    }

    @GetMapping
    public ApiResponse<TrainerDashboardResponse> getDashboard() {

        return ApiResponse.success(
                "Trainer dashboard retrieved successfully",
                dashboardService.getDashboard());
    }

    @GetMapping("/batches/{batchId}/daily")
    public ApiResponse<DailyAttendanceResponse> getDailyOverview(

            @PathVariable Long batchId,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date) {

        return ApiResponse.success(
                "Daily attendance overview retrieved",
                dailyAttendanceService.getDailyOverview(
                        batchId, date));
    }
}
