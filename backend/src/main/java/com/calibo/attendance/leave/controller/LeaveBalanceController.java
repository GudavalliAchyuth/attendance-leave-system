
package com.calibo.attendance.leave.controller;

import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.leave.dto.LeaveBalanceResponse;
import com.calibo.attendance.leave.service.LeaveBalanceService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/leaves")
@PreAuthorize("hasRole('LEARNER')")
public class LeaveBalanceController {

    private final LeaveBalanceService leaveBalanceService;

    public LeaveBalanceController(
            LeaveBalanceService leaveBalanceService) {

        this.leaveBalanceService = leaveBalanceService;
    }

    @GetMapping("/me/balance")
    public ApiResponse<LeaveBalanceResponse> getOwnBalance(

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate) {

        return ApiResponse.success(
                "Leave balance retrieved successfully",
                leaveBalanceService.getOwnBalance(
                        fromDate, toDate));
    }
}
