package com.calibo.attendance.report.service;

import com.calibo.attendance.assignment.repository.LearnerBatchRepository;
import com.calibo.attendance.assignment.repository.TrainerBatchRepository;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.attendance.service.DashboardSummaryService;

import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.batch.mapper.BatchMapper;

import com.calibo.attendance.learner.entity.Learner;
import java.math.BigDecimal;
import com.calibo.attendance.report.dto.BatchReportResponse;
import com.calibo.attendance.report.dto.LearnerReportRow;

import com.calibo.attendance.settings.service.SystemSettingsReader;
import com.calibo.attendance.trainer.mapper.TrainerMapper;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.calibo.attendance.report.dto.ReportPeriod;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@Transactional(readOnly = true)
public class BatchReportService {

    private final ReportSupportService reportSupportService;
    private final ReportCalculationService reportCalculationService;
    private final DashboardSummaryService dashboardSummaryService;

    private final LearnerBatchRepository learnerBatchRepository;
    private final TrainerBatchRepository trainerBatchRepository;

    private final BatchMapper batchMapper;
    private final TrainerMapper trainerMapper;

    private final SystemSettingsReader settingsReader;
    private final Clock clock;

    public BatchReportService(
            ReportSupportService reportSupportService,
            ReportCalculationService reportCalculationService,
            DashboardSummaryService dashboardSummaryService,
            LearnerBatchRepository learnerBatchRepository,
            TrainerBatchRepository trainerBatchRepository,
            BatchMapper batchMapper,
            TrainerMapper trainerMapper,
            SystemSettingsReader settingsReader,
            Clock clock) {

        this.reportSupportService = reportSupportService;
        this.reportCalculationService = reportCalculationService;
        this.dashboardSummaryService = dashboardSummaryService;

        this.learnerBatchRepository = learnerBatchRepository;
        this.trainerBatchRepository = trainerBatchRepository;

        this.batchMapper = batchMapper;
        this.trainerMapper = trainerMapper;

        this.settingsReader = settingsReader;
        this.clock = clock;
    }

    public BatchReportResponse getBatchReport(
            Long batchId,
            LocalDate fromDate,
            LocalDate toDate,
            int page,
            int size) {

        reportSupportService.validatePagination(page, size);

        Batch batch =
                reportSupportService.requireBatchAccess(
                        batchId, fromDate, toDate);

        BatchReportData data =
                calculateBatchData(batch, fromDate, toDate);

        long completedLearners = data.rows()
                .stream()
                .filter(LearnerReportRow::calculationComplete)
                .count();

        long pendingLearners =
                data.rows().size() - completedLearners;

        long currentlyActiveLearners =
                learnerBatchRepository
                        .findActiveRosterOnDate(
                                batchId,
                                settingsReader.today())
                        .size();

        var trainers =
                trainerBatchRepository
                        .findBatchTrainersOnDate(
                                batchId, toDate)
                        .stream()
                        .map(assignment ->
                                assignment.getTrainer())
                        .distinct()
                        .map(trainerMapper::toSummary)
                        .toList();

        return new BatchReportResponse(
                batchMapper.toSummary(batch),
                fromDate,
                toDate,
                data.rows().size(),
                currentlyActiveLearners,
                completedLearners,
                pendingLearners,
                data.summary(),
                data.averageLearnerAttendance(),
                trainers,
                reportSupportService.paginate(
                        data.rows(), page, size),
                clock.instant());
    }
    BatchReportData exportBatchData(
        Long batchId,
        LocalDate fromDate,
        LocalDate toDate) {

    Batch batch = reportSupportService.requireBatchAccess(
            batchId, fromDate, toDate);

    return calculateBatchData(
            batch, fromDate, toDate);
}
    BatchReportData calculateBatchData(
            Batch batch,
            LocalDate fromDate,
            LocalDate toDate) {

        return calculatePeriods(batch, List.of(new ReportPeriod(fromDate, toDate)));
    }

    record AssignedMonth(Batch batch, List<ReportPeriod> periods) {}

    List<AssignedMonth> assignedMonths(LocalDate first, LocalDate last) {
        reportSupportService.validatePeriod(first, last);
        Long trainer = reportSupportService.assignedReportTrainer();
        Map<Long, Batch> batches = new TreeMap<>();
        Map<Long, java.util.SortedSet<LocalDate>> dates = new TreeMap<>();
        for (var assignment : trainerBatchRepository.reportMemberships(trainer, first, last)) {
            var batch = assignment.getBatch();
            for (var day = first; !day.isAfter(last); day = day.plusDays(1)) {
                if (!assignment.isAssignedOn(day) || day.isBefore(batch.getStartDate())
                        || (batch.getEndDate() != null && day.isAfter(batch.getEndDate()))) continue;
                batches.put(batch.getId(), batch);
                dates.computeIfAbsent(batch.getId(), ignored -> new java.util.TreeSet<>()).add(day);
            }
        }
        return batches.values().stream().map(batch ->
                new AssignedMonth(batch, ReportPeriod.ranges(dates.get(batch.getId())))).toList();
    }

    BatchReportData calculatePeriods(Batch batch, List<ReportPeriod> periods) {
        if (periods.isEmpty()) throw new IllegalArgumentException("Empty report period");
        for (var period : periods) {
            reportSupportService.requireBatchAccess(batch.getId(), period.from(), period.to());
        }
        var fromDate = periods.getFirst().from();
        var toDate = periods.getLast().to();
        Map<Long, Learner> learners = new TreeMap<>();

        learnerBatchRepository
                .findReportAssignments(batch.getId(), fromDate, toDate)
                .stream()
                .filter(assignment -> periods.stream().anyMatch(period ->
                        period.overlaps(assignment.getAssignedFrom(), assignment.getAssignedTo())))
                .forEach(assignment ->
                        learners.put(
                                assignment.getLearner().getId(),
                                assignment.getLearner()));

        List<LearnerReportRow> rows =
                new ArrayList<>(learners.size());

        List<AttendanceSummaryResponse> summaries =
                new ArrayList<>(learners.size());

        var holidays = learners.isEmpty() ? java.util.Set.<LocalDate>of()
                : reportCalculationService.holidayDates(batch, fromDate, toDate);

        for (Learner learner : learners.values()) {

            // Calculate only authorized intervals. Combine raw totals before rounding.
            var parts = periods.stream().map(period -> reportCalculationService.calculate(
                    learner, batch, period.from(), period.to(), null, holidays)).toList();
            var summary = parts.size() == 1 ? parts.getFirst()
                    : dashboardSummaryService.combine(fromDate, toDate, parts);

            summaries.add(summary);

            rows.add(
                    reportSupportService.toLearnerRow(
                            learner,
                            batch,
                            summary));
        }

        AttendanceSummaryResponse combinedSummary =
                dashboardSummaryService.combine(
                        fromDate,
                        toDate,
                        summaries);

        return new BatchReportData(
                List.copyOf(rows),
                combinedSummary,
                dashboardSummaryService.averageLearnerAttendance(
                summaries));
    }

    record BatchReportData(
            List<LearnerReportRow> rows,
            AttendanceSummaryResponse summary,
            BigDecimal averageLearnerAttendance)
             {
    }
}
