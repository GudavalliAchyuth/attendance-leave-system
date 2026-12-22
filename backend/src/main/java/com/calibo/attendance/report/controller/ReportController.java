
package com.calibo.attendance.report.controller;

import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.report.dto.*;
import com.calibo.attendance.report.service.*;

import jakarta.validation.Valid;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final DailyReportService dailyReportService;
    private final MonthlyReportService monthlyReportService;
    private final BatchReportService batchReportService;
    private final IndividualReportService individualReportService;
    private final ReportExportService reportExportService;

    public ReportController(
            DailyReportService dailyReportService,
            MonthlyReportService monthlyReportService,
            BatchReportService batchReportService,
            IndividualReportService individualReportService,
            ReportExportService reportExportService) {

        this.dailyReportService = dailyReportService;
        this.monthlyReportService = monthlyReportService;
        this.batchReportService = batchReportService;
        this.individualReportService = individualReportService;
        this.reportExportService = reportExportService;
    }

    @GetMapping("/daily")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ApiResponse<DailyReportResponse> getDailyReport(

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,

            @RequestParam(required = false)
            Long batchId,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size) {

        return ApiResponse.success(
                "Daily report retrieved successfully",
                dailyReportService.getDailyReport(
                        date,
                        batchId,
                        page,
                        size));
    }

    @GetMapping("/monthly/batches")
    @PreAuthorize("hasRole('TRAINER')")
    public ApiResponse<java.util.List<MonthlyReportService.BatchOption>> trainerBatches(
            @RequestParam @DateTimeFormat(pattern = "uuuu-MM") YearMonth month) {
        return ApiResponse.success("Assigned batches", monthlyReportService.trainerBatches(month));
    }

    @GetMapping("/monthly")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ApiResponse<MonthlyReportResponse> getMonthlyReport(

            @RequestParam(required = false)
            @DateTimeFormat(pattern = "uuuu-MM")
            YearMonth month,

            @RequestParam(required = false)
            Long batchId,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size) {

        return ApiResponse.success(
                "Monthly report retrieved successfully",
                monthlyReportService.getMonthlyReport(
                        month,
                        batchId,
                        page,
                        size));
    }

    @GetMapping("/batches/{batchId}")
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ApiResponse<BatchReportResponse> getBatchReport(

            @PathVariable Long batchId,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size) {

        return ApiResponse.success(
                "Batch report retrieved successfully",
                batchReportService.getBatchReport(
                        batchId,
                        fromDate,
                        toDate,
                        page,
                        size));
    }

    @GetMapping("/learners/{learnerId}")
    @PreAuthorize("hasAnyRole('ADMIN','LEARNER')")
    public ApiResponse<IndividualReportResponse>
    getIndividualReport(

            @PathVariable Long learnerId,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size) {

        return ApiResponse.success(
                "Individual report retrieved successfully",
                individualReportService.getIndividualReport(
                        learnerId,
                        fromDate,
                        toDate,
                        page,
                        size));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('LEARNER')")
    public ApiResponse<IndividualReportResponse> getOwnReport(

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size) {

        return ApiResponse.success(
                "Personal report retrieved successfully",
                individualReportService.getOwnReport(
                        fromDate,
                        toDate,
                        page,
                        size));
    }

    @PostMapping("/export")
    @PreAuthorize(
            "hasAnyRole('ADMIN','TRAINER','LEARNER')")
    public ResponseEntity<byte[]> exportReport(

            @Valid @RequestBody
            ReportExportRequest request) {

        var report =
                reportExportService.exportReport(request);

        return ResponseEntity.ok()

                .contentType(
                        MediaType.parseMediaType(
                                report.contentType()))

                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(report.filename())
                                .build()
                                .toString())

                .header(
                        "X-Content-Type-Options",
                        "nosniff")

                .cacheControl(CacheControl.noStore())

                .contentLength(report.content().length)

                .body(report.content());
    }
}
