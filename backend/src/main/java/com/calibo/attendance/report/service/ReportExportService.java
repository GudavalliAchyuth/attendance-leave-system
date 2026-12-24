package com.calibo.attendance.report.service;

import com.calibo.attendance.attendance.dto.AttendanceResponse;
import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.common.dto.PageResponse;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.report.dto.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.IntFunction;

@Service
@Transactional(readOnly = true)
public class ReportExportService {

    private static final int PAGE_SIZE = 100;
    private static final int MAX_EXPORT_ROWS = 20000;

    private final DailyReportService dailyReportService;
    private final MonthlyReportService monthlyReportService;
    private final BatchReportService batchReportService;
    private final IndividualReportService individualReportService;

    private final ReportFileWriter fileWriter;
    private final AuthorizationService authorizationService;

    public ReportExportService(
            DailyReportService dailyReportService,
            MonthlyReportService monthlyReportService,
            BatchReportService batchReportService,
            IndividualReportService individualReportService,
            ReportFileWriter fileWriter,
            AuthorizationService authorizationService) {

        this.dailyReportService = dailyReportService;
        this.monthlyReportService = monthlyReportService;
        this.batchReportService = batchReportService;
        this.individualReportService = individualReportService;
        this.fileWriter = fileWriter;
        this.authorizationService = authorizationService;
    }

    public ExportedReport exportReport(
            ReportExportRequest request) {

        authorizationService.requirePermission(
                Permission.REPORT_EXPORT);

        if (request == null
                || request.reportType() == null
                || request.format() == null
                || request.filters() == null
                || !request.isReportSelectionValid()) {

            throw new BadRequestException(
                    "Invalid report export request");
        }

        if (authorizationService.getCurrentUser().isLearner()
                && request.reportType() != ReportType.INDIVIDUAL) {
            throw new com.calibo.attendance.common.exception.ForbiddenException(
                    "Learners can export only their own individual reports");
        }

        ReportFilterRequest filters = request.filters();

        validateFilters(request.reportType(), filters);

        ReportTable table = switch (request.reportType()) {

            case DAILY -> attendanceTable(
                    collectPages(page ->
                            dailyReportService.getDailyReport(
                                    filters.fromDate(),
                                    filters.batchId(),
                                    page,
                                    PAGE_SIZE)
                                    .records()));

            case MONTHLY -> monthlyTable(filters);

            case BATCH -> batchTable(filters);

            case INDIVIDUAL -> individualTable(
                    individualReportService.getIndividualReport(
                            filters.learnerId(),
                            filters.fromDate(),
                            filters.toDate(),
                            0,
                            PAGE_SIZE));
        };

        byte[] content = fileWriter.write(
                request.format(),
                table.headers(),
                table.rows());

        boolean excel =
                request.format() == ReportExportFormat.EXCEL;

        String filename =
                request.reportType().name()
                        .toLowerCase(Locale.ROOT)
                        + "-report-"
                        + filters.fromDate()
                        + (excel ? ".xlsx" : ".csv");

        String contentType = excel
                ? "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                : "text/csv;charset=UTF-8";

        return new ExportedReport(
                filename,
                contentType,
                content);
    }

    private void validateFilters(
            ReportType reportType,
            ReportFilterRequest filters) {

        if (filters.fromDate() == null
                || filters.toDate() == null
                || filters.fromDate()
                        .isAfter(filters.toDate())) {

            throw new BadRequestException(
                    "Invalid export date range");
        }

        if (filters.trainerId() != null
                || filters.status() != null) {

            throw new BadRequestException(
                    "Trainer and status export filters are not supported");
        }

        if (reportType != ReportType.INDIVIDUAL
                && filters.learnerId() != null) {

            throw new BadRequestException(
                    "Learner filter requires an individual report");
        }

        if (reportType == ReportType.INDIVIDUAL
                && filters.batchId() != null) {

            throw new BadRequestException(
                    "Batch filter is not supported for individual exports");
        }
    }

    private <T> List<T> collectPages(
            IntFunction<PageResponse<T>> pageLoader) {

        List<T> records = new ArrayList<>();

        int pageNumber = 0;

        while (true) {

            PageResponse<T> page =
                    pageLoader.apply(pageNumber);

            if (page.totalElements() > MAX_EXPORT_ROWS) {

                throw new BadRequestException(
                        "Export exceeds 20000 rows. "
                        + "Please select a smaller reporting period");
            }

            records.addAll(page.content());

            if (records.size() > MAX_EXPORT_ROWS) {

                throw new BadRequestException(
                        "Export row limit exceeded");
            }

            pageNumber++;

            if (pageNumber >= page.totalPages()
                    || page.content().isEmpty()) {

                break;
            }
        }

        return records;
    }

    private ReportTable attendanceTable(
            List<AttendanceResponse> records) {

        List<String> headers = List.of(
                "Learner Code",
                "Learner Name",
                "Batch Code",
                "Batch Name",
                "Attendance Date",
                "Status",
                "Leave Fraction",
                "Marked By",
                "Remarks");

        List<List<Object>> rows =
                new ArrayList<>();

        for (AttendanceResponse record : records) {

            rows.add(Arrays.asList(
                    record.learner().learnerCode(),
                    record.learner().fullName(),
                    record.batch().batchCode(),
                    record.batch().batchName(),
                    record.attendanceDate(),
                    record.status(),
                    record.leaveFraction(),
                    record.markedByName(),
                    record.remarks()));
        }

        return new ReportTable(headers, rows);
    }

    // Batch report with weighted and average learner attendance.
private ReportTable batchTable(
        ReportFilterRequest filters) {

    var data = batchReportService.exportBatchData(
            filters.batchId(),
            filters.fromDate(),
            filters.toDate());

    if (data.rows().size() > MAX_EXPORT_ROWS) {
        throw new BadRequestException(
                "Export exceeds 20000 rows. "
                + "Please select a smaller reporting period");
    }

    var table = learnerTable(data.rows());

    var headers = new ArrayList<>(table.headers());

    headers.add("Report Weighted Attendance Percentage");
    headers.add("Report Average Learner Attendance");

    var rows = new ArrayList<List<Object>>();

    boolean firstRow = true;

    for (var values : table.rows()) {

        var row = new ArrayList<>(values);

        row.add(firstRow
                ? data.summary().attendancePercentage()
                : null);

        row.add(firstRow
                ? data.averageLearnerAttendance()
                : null);

        rows.add(row);
        firstRow = false;
    }

    return new ReportTable(headers, rows);
}

    // Monthly report with aggregate attendance metrics.
    private ReportTable monthlyTable(
            ReportFilterRequest filters) {

        var data = monthlyReportService.monthlyData(
                YearMonth.from(filters.fromDate()),
                filters.batchId());

        if (data.rows().size() > MAX_EXPORT_ROWS) {
            throw new BadRequestException(
                    "Export exceeds 20000 rows. "
                    + "Select a smaller batch.");
        }

        var table = learnerTable(data.rows());

        var headers = new ArrayList<>(table.headers());

        headers.add("Report Weighted Attendance Percentage");
        headers.add("Report Average Learner Attendance");

        boolean hasPeriods = !data.periods().isEmpty();

        String coverage = data.periods().stream()
                .map(ReportPeriod::label)
                .collect(java.util.stream.Collectors
                        .joining(", "));

        if (hasPeriods) {
            headers.add("Trainer assignment dates");
        }

        var rows = new ArrayList<List<Object>>();

        boolean firstRow = true;

        for (var values : table.rows()) {

            var row = new ArrayList<>(values);

            row.add(firstRow
                    ? data.summary().attendancePercentage()
                    : null);

            row.add(firstRow
                    ? data.averageLearnerAttendance()
                    : null);

            if (hasPeriods) {
                row.add(coverage);
            }

            rows.add(row);

            firstRow = false;
        }

        return new ReportTable(headers, rows);
    }

    private ReportTable learnerTable(
            List<LearnerReportRow> learners) {

        List<String> headers = List.of(
                "Learner Code",
                "Learner Name",
                "Batch Code",
                "Batch Name",
                "Working Days",
                "Present Days",
                "Absent Days",
                "Late Days",
                "Pending Days",
                "Full Day Leave",
                "Half Day Leave",
                "Approved Leave Days",
                "Eligible Attendance Days",
                "Attended Days",
                "Attendance Percentage",
                "Calculation Complete");

        List<List<Object>> rows =
                new ArrayList<>();

        for (LearnerReportRow learner : learners) {

            rows.add(Arrays.asList(
                    learner.learner().learnerCode(),
                    learner.learner().fullName(),

                    learner.batch() == null
                            ? null
                            : learner.batch().batchCode(),

                    learner.batch() == null
                            ? null
                            : learner.batch().batchName(),

                    learner.workingDays(),
                    learner.presentDays(),
                    learner.absentDays(),
                    learner.lateDays(),
                    learner.pendingDays(),
                    learner.fullDayLeaveDays(),
                    learner.halfDayLeaveDays(),
                    learner.approvedLeaveDays(),
                    learner.eligibleAttendanceDays(),
                    learner.attendedDays(),
                    learner.attendancePercentage(),
                    learner.calculationComplete()));
        }

        return new ReportTable(headers, rows);
    }

    private ReportTable individualTable(
            IndividualReportResponse report) {

        List<String> headers = List.of(
                "Learner Code",
                "Learner Name",
                "From Date",
                "To Date",
                "Working Days",
                "Present Days",
                "Absent Days",
                "Late Days",
                "Pending Days",
                "Approved Leave Days",
                "Eligible Attendance Days",
                "Attended Days",
                "Attendance Percentage",
                "Calculation Complete",
                "Row Type",
                "Application ID",
                "Leave Type",
                "Leave From",
                "Leave To",
                "Leave Status",
                "Submitted UTC");

        var summary = report.attendanceSummary();

        List<Object> row = Arrays.asList(
                report.learner().learnerCode(),
                report.learner().fullName(),
                report.fromDate(),
                report.toDate(),
                summary.workingDays(),
                summary.presentDays(),
                summary.absentDays(),
                summary.lateDays(),
                summary.pendingDays(),
                summary.approvedLeaveDays(),
                summary.eligibleAttendanceDays(),
                summary.attendedDays(),
                summary.attendancePercentage(),
                summary.calculationComplete(),
                "Summary",
                null,
                null,
                null,
                null,
                null,
                null);

        if (report.leaveHistory().size() >= MAX_EXPORT_ROWS) {
            throw new BadRequestException(
                    "Too many applications. Select a shorter period.");
        }

        List<List<Object>> rows = new ArrayList<>();

        rows.add(row);

        for (var application : report.leaveHistory()) {

            // Leave numeric totals blank on detail rows
            // to avoid double counting.
            List<Object> detail =
                    new ArrayList<>(row.subList(0, 4));

            detail.addAll(
                    java.util.Collections.nCopies(10, null));

            java.util.Collections.addAll(
                    detail,
                    "Leave",
                    application.id().toString(),
                    application.leaveType(),
                    application.fromDate(),
                    application.toDate(),
                    application.status(),
                    application.submittedAt());

            rows.add(detail);
        }

        return new ReportTable(headers, rows);
    }

    private record ReportTable(
            List<String> headers,
            List<List<Object>> rows) {
    }

    public record ExportedReport(
            String filename,
            String contentType,
            byte[] content) {
    }
}