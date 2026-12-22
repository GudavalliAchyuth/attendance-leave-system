package com.calibo.attendance.report.controller;

import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.report.dto.ReportExportFormat;
import com.calibo.attendance.report.service.TrainerLearnerReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;

@RestController
@RequestMapping("/api/reports/trainer/learner")
@PreAuthorize("hasRole('TRAINER')")
public class TrainerLearnerReportController {
    private final TrainerLearnerReportService reports;

    public TrainerLearnerReportController(TrainerLearnerReportService reports) {
        this.reports = reports;
    }

    @GetMapping
    public ApiResponse<TrainerLearnerReportService.Detail> detail(
            @RequestParam @DateTimeFormat(pattern = "uuuu-MM") YearMonth month,
            @RequestParam Long batchId, @RequestParam Long learnerId) {
        return ApiResponse.success("Learner report", reports.read(month, batchId, learnerId));
    }

    @PostMapping("/export")
    public ResponseEntity<byte[]> download(
            @RequestParam @DateTimeFormat(pattern = "uuuu-MM") YearMonth month,
            @RequestParam Long batchId, @RequestParam Long learnerId,
            @RequestParam ReportExportFormat format) {
        var bytes = reports.export(month, batchId, learnerId, format);
        boolean excel = format == ReportExportFormat.EXCEL;
        var file = "learner-" + learnerId + "-batch-" + batchId + "-" + month + (excel ? ".xlsx" : ".csv");
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(file).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.parseMediaType(excel
                        ? "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                        : "text/csv;charset=UTF-8")).body(bytes);
    }
}
