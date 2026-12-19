
package com.calibo.attendance.report.service;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.attendance.service.DashboardSummaryService;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;

import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.batch.repository.BatchRepository;

import com.calibo.attendance.common.exception.BadRequestException;

import com.calibo.attendance.report.dto.LearnerReportRow;
import com.calibo.attendance.report.dto.MonthlyReportResponse;

import com.calibo.attendance.settings.service.SystemSettingsReader;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class MonthlyReportService {

    private final ReportSupportService reportSupportService;
    private final BatchReportService batchReportService;
    private final DashboardSummaryService dashboardSummaryService;

    private final BatchRepository batchRepository;

    private final AuthorizationService authorizationService;
    private final SystemSettingsReader settingsReader;
    private final Clock clock;

    public MonthlyReportService(
            ReportSupportService reportSupportService,
            BatchReportService batchReportService,
            DashboardSummaryService dashboardSummaryService,
            BatchRepository batchRepository,
            AuthorizationService authorizationService,
            SystemSettingsReader settingsReader,
            Clock clock) {

        this.reportSupportService = reportSupportService;
        this.batchReportService = batchReportService;
        this.dashboardSummaryService = dashboardSummaryService;

        this.batchRepository = batchRepository;

        this.authorizationService = authorizationService;
        this.settingsReader = settingsReader;
        this.clock = clock;
    }

    public MonthlyReportResponse getMonthlyReport(
            YearMonth requestedMonth,
            Long batchId,
            int page,
            int size) {

        reportSupportService.validatePagination(page, size);

        LocalDate today = settingsReader.today();

        YearMonth currentMonth = YearMonth.from(today);

        YearMonth month = requestedMonth == null
                ? currentMonth
                : requestedMonth;

        if (month.isAfter(currentMonth)) {

            throw new BadRequestException(
                    "Monthly reports cannot include future months");
        }

        LocalDate fromDate = month.atDay(1);

        LocalDate toDate = month.equals(currentMonth)
                ? today
                : month.atEndOfMonth();

        reportSupportService.validatePeriod(
                fromDate, toDate);

        List<Batch> batches;

        String batchName = null;

        if (batchId != null) {

            Batch batch =
                    reportSupportService.requireBatchAccess(
                            batchId,
                            fromDate,
                            toDate);

            batches = List.of(batch);

            batchName = batch.getBatchName();

        } else {

            authorizationService.requireAdmin();

            authorizationService.requirePermission(
                    Permission.REPORT_READ_ALL);

            batches = batchRepository.findAll()
                    .stream()
                    .filter(batch ->
                            !batch.getStartDate()
                                    .isAfter(toDate)
                            && (batch.getEndDate() == null
                                || !batch.getEndDate()
                                        .isBefore(fromDate)))
                    .sorted(
                            Comparator.comparing(Batch::getId))
                    .toList();
        }

        List<LearnerReportRow> rows =
                new ArrayList<>();

        List<AttendanceSummaryResponse> summaries =
                new ArrayList<>();

        Set<Long> uniqueLearnerIds =
                new HashSet<>();

        for (Batch batch : batches) {

            var data =
                    batchReportService.calculateBatchData(
                            batch,
                            fromDate,
                            toDate);

            rows.addAll(data.rows());

            summaries.add(data.summary());

            data.rows()
                    .forEach(row ->
                            uniqueLearnerIds.add(
                                    row.learner().id()));
        }

        rows.sort(
                Comparator.comparing(
                        (LearnerReportRow row) ->
                                row.batch().id())
                        .thenComparing(
                                row -> row.learner().id()));

        AttendanceSummaryResponse combinedSummary =
                dashboardSummaryService.combine(
                        fromDate,
                        toDate,
                        summaries);

        return new MonthlyReportResponse(
                month,
                batchId,
                batchName,
                uniqueLearnerIds.size(),
                batches.size(),
                combinedSummary,
                reportSupportService.paginate(
                        rows, page, size),
                clock.instant());
    }
}
