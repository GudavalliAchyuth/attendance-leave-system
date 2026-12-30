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
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.calibo.attendance.report.dto.ReportPeriod;
import com.calibo.attendance.common.exception.ForbiddenException;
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

    public record BatchOption(Long id, String batchCode, String batchName) {}

    public List<BatchOption> trainerBatches(YearMonth month) {
        var end = reportEnd(month);
        return batchReportService.assignedMonths(month.atDay(1), end).stream()
                .map(row -> new BatchOption(row.batch().getId(), row.batch().getBatchCode(),
                        row.batch().getBatchName())).toList();
    }

    LocalDate reportEnd(YearMonth month) {
        var today = settingsReader.today();
        if (month == null || month.getYear() < 1 || month.isAfter(YearMonth.from(today))) {
            throw new BadRequestException("Select a current or previous month");
        }
        return month.equals(YearMonth.from(today)) ? today : month.atEndOfMonth();
    }

    record MonthlyData(
        YearMonth month,
        String name,
        int learners,
        int batches,
        AttendanceSummaryResponse summary,
        List<LearnerReportRow> rows,
        List<ReportPeriod> periods,
        BigDecimal averageLearnerAttendance) {
}

    public MonthlyReportResponse getMonthlyReport(
            YearMonth requestedMonth,
            Long batchId,
            int page,
            int size) {

        reportSupportService.validatePagination(page, size);

        var data = monthlyData(requestedMonth, batchId);
        return new MonthlyReportResponse(
        data.month(),
        batchId,
        data.name(),
        data.learners(),
        data.batches(),
        data.summary(),
        reportSupportService.paginate(
                data.rows(), page, size),
        clock.instant(),
        data.periods(),
        data.averageLearnerAttendance());
    }

    // The export path uses this same checked snapshot once, before any paging.
    MonthlyData monthlyData(YearMonth requestedMonth, Long batchId) {
        YearMonth month = requestedMonth == null ? YearMonth.from(settingsReader.today()) : requestedMonth;
        LocalDate fromDate = month.atDay(1);
        LocalDate toDate = reportEnd(month);
        reportSupportService.validatePeriod(fromDate, toDate);
        List<Batch> batches;
        String batchName = null;
        List<ReportPeriod> periods = List.of();

        if (batchId != null && authorizationService.getCurrentUser().isTrainer()) {
            var scope = batchReportService.assignedMonths(fromDate, toDate).stream()
                    .filter(item -> batchId.equals(item.batch().getId()))
                    .findFirst().orElseThrow(() ->
                            new ForbiddenException("No assignment for this batch in the selected month"));
            batches = List.of(scope.batch());
            batchName = scope.batch().getBatchName();
            periods = scope.periods();
        } else if (batchId != null) {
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

            batches = batchRepository.findReportBatches(fromDate, toDate);
        }

        List<LearnerReportRow> rows =
                new ArrayList<>();

        List<AttendanceSummaryResponse> summaries =
                new ArrayList<>(batches.size());

        Set<Long> uniqueLearnerIds =
                new HashSet<>();

        for (Batch batch : batches) {

            var data =
                    periods.isEmpty()
                            ? batchReportService.calculateBatchData(batch, fromDate, toDate)
                            : batchReportService.calculatePeriods(batch, periods);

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

        var combinedSummary = periods.isEmpty()
                ? dashboardSummaryService.combine(fromDate, toDate, summaries)
                : summaries.getFirst();
        return new MonthlyData(
        month,
        batchName,
        uniqueLearnerIds.size(),
        batches.size(),
        combinedSummary,
        List.copyOf(rows),
        periods,
        calculateUniqueLearnerAverage(rows));
    }
    private BigDecimal calculateUniqueLearnerAverage(
        List<LearnerReportRow> rows) {

    Map<Long, BigDecimal> attended = new HashMap<>();
    Map<Long, BigDecimal> eligible = new HashMap<>();

    for (LearnerReportRow row : rows) {

        Long learnerId = row.learner().id();

        attended.merge(
                learnerId,
                row.attendedDays(),
                BigDecimal::add);

        eligible.merge(
                learnerId,
                row.eligibleAttendanceDays(),
                BigDecimal::add);
    }

    List<BigDecimal> percentages = new ArrayList<>(eligible.size());

    for (Long learnerId : eligible.keySet()) {

        percentages.add(
                dashboardSummaryService.calculatePercentage(
                        attended.get(learnerId),
                        eligible.get(learnerId)));
    }

    return dashboardSummaryService.averagePercentages(
            percentages);
}

    public List<LearnerReportRow> chatLearnerRows(YearMonth month, String target) {
        authorizationService.requireAdminOrTrainer();
        authorizationService.requirePermission(Permission.CHATBOT_ACCESS);
        List<LearnerReportRow> rows = new ArrayList<>();
        if (authorizationService.getCurrentUser().isAdmin()) {
            rows.addAll(monthlyData(month,null).rows());
        } else {
            authorizationService.requirePermission(Permission.REPORT_READ_ASSIGNED);
            for (var option : trainerBatches(month)) rows.addAll(monthlyData(month,option.id()).rows());
        }
        return rows.stream().filter(row -> target.equalsIgnoreCase(row.learner().learnerCode())
                || target.equalsIgnoreCase(row.learner().fullName())).toList();
    }


}
