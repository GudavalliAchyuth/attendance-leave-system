
package com.calibo.attendance.leave.controller;

import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.common.dto.PageResponse;
import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.leave.dto.*;
import com.calibo.attendance.leave.service.LeaveService;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/leaves")
public class LeaveController {

    private final LeaveService leaveService;

    public LeaveController(LeaveService leaveService) {

        this.leaveService = leaveService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('LEARNER')")
    public ApiResponse<LeaveResponse> applyLeave(
            @Valid @RequestBody CreateLeaveRequest request) {

        return ApiResponse.success(
                "Leave application submitted successfully",
                leaveService.applyLeave(request));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('LEARNER')")
    public ApiResponse<PageResponse<LeaveResponse>>
            getOwnApplications(

            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return ApiResponse.success(
                "Leave applications retrieved successfully",
                PageResponse.from(
                        leaveService.getOwnApplications(page, size)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ApiResponse<PageResponse<LeaveResponse>>
            getApplications(

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate,

            @RequestParam(required = false)
            LeaveStatus status,

            @RequestParam(required = false)
            Long learnerId,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size) {

        return ApiResponse.success(
                "Leave applications retrieved successfully",
                PageResponse.from(
                        leaveService.getApplications(
                                fromDate,
                                toDate,
                                status,
                                learnerId,
                                page,
                                size)));
    }

    @GetMapping("/{leaveId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER', 'LEARNER')")
    public ApiResponse<LeaveResponse> getLeave(
            @PathVariable Long leaveId) {

        return ApiResponse.success(
                "Leave application retrieved successfully",
                leaveService.getLeave(leaveId));
    }

    @PatchMapping("/{leaveId}/decision")
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ApiResponse<LeaveResponse> decideLeave(
            @PathVariable Long leaveId,
            @Valid @RequestBody LeaveDecisionRequest request) {

        return ApiResponse.success(
                "Leave decision recorded successfully",
                leaveService.decideLeave(leaveId, request));
    }

    @PatchMapping("/{leaveId}/cancel")
    @PreAuthorize("hasRole('LEARNER')")
    public ApiResponse<LeaveResponse> cancelLeave(
            @PathVariable Long leaveId) {

        return ApiResponse.success(
                "Leave application cancelled successfully",
                leaveService.cancelLeave(leaveId));
    }
}
