
package com.calibo.attendance.audit.controller;

import com.calibo.attendance.audit.dto.AttendanceAuditResponse;
import com.calibo.attendance.audit.service.AttendanceAuditService;
import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.common.dto.PageResponse;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/attendance/audit")
@PreAuthorize("hasRole('ADMIN')")
public class AttendanceAuditController {

    private final AttendanceAuditService auditService;

    public AttendanceAuditController(
            AttendanceAuditService auditService) {

        this.auditService = auditService;
    }

    @GetMapping("/records/{attendanceId}")
    public ApiResponse<PageResponse<AttendanceAuditResponse>>
            getAttendanceAudit(

                    @PathVariable Long attendanceId,

                    @RequestParam(defaultValue = "0")
                    int page,

                    @RequestParam(defaultValue = "20")
                    int size) {

        return ApiResponse.success(
                "Attendance audit history retrieved",
                PageResponse.from(
                        auditService.getAttendanceAudit(
                                attendanceId,
                                page,
                                size)));
    }

    @GetMapping("/learners/{learnerId}")
    public ApiResponse<PageResponse<AttendanceAuditResponse>>
            getLearnerAudit(

                    @PathVariable Long learnerId,

                    @RequestParam(defaultValue = "0")
                    int page,

                    @RequestParam(defaultValue = "20")
                    int size) {

        return ApiResponse.success(
                "Learner audit history retrieved",
                PageResponse.from(
                        auditService.getLearnerAudit(
                                learnerId,
                                page,
                                size)));
    }

    @GetMapping("/batches/{batchId}")
    public ApiResponse<PageResponse<AttendanceAuditResponse>>
            getBatchAudit(

                    @PathVariable Long batchId,

                    @RequestParam
                    @DateTimeFormat(
                            iso = DateTimeFormat.ISO.DATE)
                    LocalDate fromDate,

                    @RequestParam
                    @DateTimeFormat(
                            iso = DateTimeFormat.ISO.DATE)
                    LocalDate toDate,

                    @RequestParam(defaultValue = "0")
                    int page,

                    @RequestParam(defaultValue = "20")
                    int size) {

        return ApiResponse.success(
                "Batch audit history retrieved",
                PageResponse.from(
                        auditService.getBatchAudit(
                                batchId,
                                fromDate,
                                toDate,
                                page,
                                size)));
    }
}
