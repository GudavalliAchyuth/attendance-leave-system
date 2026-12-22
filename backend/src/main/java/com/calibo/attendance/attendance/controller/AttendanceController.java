
package com.calibo.attendance.attendance.controller;

import com.calibo.attendance.attendance.dto.AttendanceEntryRequest;
import com.calibo.attendance.attendance.dto.BulkAttendanceRequest;
import com.calibo.attendance.attendance.dto.BulkAttendanceResponse;
import com.calibo.attendance.attendance.service.AttendanceService;
import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.attendance.dto.AttendanceCorrectionRequest;
import com.calibo.attendance.attendance.dto.AttendanceResponse;
import com.calibo.attendance.common.dto.PageResponse;
import com.calibo.attendance.common.enums.AttendanceStatus;
import jakarta.validation.Valid;
import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.attendance.service.AttendanceSummaryService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AttendanceService attendanceService;
    private final AttendanceSummaryService attendanceSummaryService;

    public AttendanceController(
        AttendanceService attendanceService,
        AttendanceSummaryService attendanceSummaryService) {

    this.attendanceService = attendanceService;
    this.attendanceSummaryService =
            attendanceSummaryService;
}

    @PostMapping("/bulk")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ApiResponse<BulkAttendanceResponse>
            markBulkAttendance(
                    @Valid @RequestBody
                    BulkAttendanceRequest request) {

        return ApiResponse.success(
                "Attendance processed successfully",
                attendanceService.markAttendance(request));
    }

    @PostMapping("/batches/{batchId}/mark")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ApiResponse<BulkAttendanceResponse>
            markIndividualAttendance(
                    @PathVariable Long batchId,

                    @RequestParam
                    @DateTimeFormat(
                            iso = DateTimeFormat.ISO.DATE)
                    LocalDate date,

                    @Valid @RequestBody
                    AttendanceEntryRequest entry) {

        BulkAttendanceRequest request =
                new BulkAttendanceRequest(
                        batchId,
                        date,
                        List.of(entry));

        return ApiResponse.success(
                "Attendance processed successfully",
                attendanceService.markAttendance(request));
    }

    @PatchMapping("/{attendanceId}/correct")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ApiResponse<AttendanceResponse> correctAttendance(
            @PathVariable Long attendanceId,

            @Valid @RequestBody
            AttendanceCorrectionRequest request) {

        return ApiResponse.success(
                "Attendance corrected successfully",
                attendanceService.correctAttendance(
                        attendanceId, request));
    }

    @GetMapping("/batches/{batchId}/daily")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ApiResponse<List<AttendanceResponse>>
            getDailyAttendance(
                    @PathVariable Long batchId,

                    @RequestParam(required = false)
                    @DateTimeFormat(
                            iso = DateTimeFormat.ISO.DATE)
                    LocalDate date) {

        return ApiResponse.success(
                "Daily attendance retrieved successfully",
                attendanceService.getDailyAttendance(
                        batchId, date));
    }

    @GetMapping("/learners/{learnerId}/history")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResponse<AttendanceResponse>>
            getLearnerHistory(
                    @PathVariable Long learnerId,

                    @RequestParam
                    @DateTimeFormat(
                            iso = DateTimeFormat.ISO.DATE)
                    LocalDate fromDate,

                    @RequestParam
                    @DateTimeFormat(
                            iso = DateTimeFormat.ISO.DATE)
                    LocalDate toDate,

                    @RequestParam(required = false) AttendanceStatus status,

                    @RequestParam(defaultValue = "0")
                    int page,

                    @RequestParam(defaultValue = "20")
                    int size) {

        return ApiResponse.success(
                "Learner attendance history retrieved",
                PageResponse.from(
                        attendanceService.getLearnerHistory(
                                learnerId,
                                fromDate,
                                toDate,
                                status,
                                page,
                                size)));
    }

    @GetMapping("/me/history")
    @PreAuthorize("hasRole('LEARNER')")
    public ApiResponse<PageResponse<AttendanceResponse>>
            getOwnHistory(

                    @RequestParam
                    @DateTimeFormat(
                            iso = DateTimeFormat.ISO.DATE)
                    LocalDate fromDate,

                    @RequestParam
                    @DateTimeFormat(
                            iso = DateTimeFormat.ISO.DATE)
                    LocalDate toDate,

                    @RequestParam(required = false) AttendanceStatus status,

                    @RequestParam(defaultValue = "0")
                    int page,

                    @RequestParam(defaultValue = "20")
                    int size) {

        return ApiResponse.success(
                "Attendance history retrieved",
                PageResponse.from(
                        attendanceService.getOwnHistory(
                                fromDate,
                                toDate,
                                status,
                                page,
                                size)));
    }

    @GetMapping("/history")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<PageResponse<AttendanceResponse>> getAcademyHistory(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) AttendanceStatus status,
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.success("Academy attendance history retrieved", PageResponse.from(
                attendanceService.getAcademyHistory(fromDate, toDate, status, keyword, page, size)));
    }

    @GetMapping("/batches/{batchId}/history")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ApiResponse<PageResponse<AttendanceResponse>>
            getBatchHistory(
                    @PathVariable Long batchId,

                    @RequestParam
                    @DateTimeFormat(
                            iso = DateTimeFormat.ISO.DATE)
                    LocalDate fromDate,

                    @RequestParam
                    @DateTimeFormat(
                            iso = DateTimeFormat.ISO.DATE)
                    LocalDate toDate,

                    @RequestParam(required = false)
                    AttendanceStatus status,

                    @RequestParam(required = false) String keyword,

                    @RequestParam(defaultValue = "0")
                    int page,

                    @RequestParam(defaultValue = "20")
                    int size) {

        return ApiResponse.success(
                "Batch attendance history retrieved",
                PageResponse.from(
                        attendanceService.getBatchHistory(
                                batchId,
                                fromDate,
                                toDate,
                                status,
                                keyword,
                                page,
                                size)));
    }


    @GetMapping("/learners/{learnerId}/summary")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<AttendanceSummaryResponse>
            getLearnerSummary(

                    @PathVariable Long learnerId,

                    @RequestParam
                    @DateTimeFormat(
                            iso = DateTimeFormat.ISO.DATE)
                    LocalDate fromDate,

                    @RequestParam
                    @DateTimeFormat(
                            iso = DateTimeFormat.ISO.DATE)
                    LocalDate toDate) {

        return ApiResponse.success(
                "Learner attendance summary retrieved",
                attendanceSummaryService.getLearnerSummary(
                        learnerId,
                        fromDate,
                        toDate));
    }

    @GetMapping("/me/summary")
    @PreAuthorize("hasRole('LEARNER')")
    public ApiResponse<AttendanceSummaryResponse>
            getOwnSummary(

                    @RequestParam
                    @DateTimeFormat(
                            iso = DateTimeFormat.ISO.DATE)
                    LocalDate fromDate,

                    @RequestParam
                    @DateTimeFormat(
                            iso = DateTimeFormat.ISO.DATE)
                    LocalDate toDate) {

        return ApiResponse.success(
                "Attendance summary retrieved",
                attendanceSummaryService.getOwnSummary(
                        fromDate,
                        toDate));
    }

    @GetMapping("/batches/{batchId}/summary")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ApiResponse<AttendanceSummaryResponse>
            getBatchSummary(

                    @PathVariable Long batchId,

                    @RequestParam
                    @DateTimeFormat(
                            iso = DateTimeFormat.ISO.DATE)
                    LocalDate fromDate,

                    @RequestParam
                    @DateTimeFormat(
                            iso = DateTimeFormat.ISO.DATE)
                    LocalDate toDate) {

        return ApiResponse.success(
                "Batch attendance summary retrieved",
                attendanceSummaryService.getBatchSummary(
                        batchId,
                        fromDate,
                        toDate));
    }

}
