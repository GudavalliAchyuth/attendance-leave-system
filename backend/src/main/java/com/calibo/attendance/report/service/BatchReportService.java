
package com.calibo.attendance.report.service;

import com.calibo.attendance.assignment.repository.LearnerBatchRepository;
import com.calibo.attendance.assignment.repository.TrainerBatchRepository;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.attendance.service.DashboardSummaryService;

import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.batch.mapper.BatchMapper;

import com.calibo.attendance.learner.entity.Learner;

import com.calibo.attendance.report.dto.BatchReportResponse;
import com.calibo.attendance.report.dto.LearnerReportRow;

import com.calibo.attendance.settings.service.SystemSettingsReader;
import com.calibo.attendance.trainer.mapper.TrainerMapper;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
                trainers,
                reportSupportService.paginate(
                        data.rows(), page, size),
                clock.instant());
    }

    BatchReportData calculateBatchData(
            Batch batch,
            LocalDate fromDate,
            LocalDate toDate) {

        reportSupportService.requireBatchAccess(
                batch.getId(), fromDate, toDate);

        Map<Long, Learner> learners = new TreeMap<>();

        learnerBatchRepository
                .findByBatch_Id(
                        batch.getId(),
                        Pageable.unpaged())
                .getContent()
                .stream()
                .filter(assignment ->
                        !assignment.getAssignedFrom()
                                .isAfter(toDate)
                        && (assignment.getAssignedTo() == null
                            || !assignment.getAssignedTo()
                                    .isBefore(fromDate)))
                .forEach(assignment ->
                        learners.put(
                                assignment.getLearner().getId(),
                                assignment.getLearner()));

        List<LearnerReportRow> rows =
                new ArrayList<>();

        List<AttendanceSummaryResponse> summaries =
                new ArrayList<>();

        for (Learner learner : learners.values()) {

            AttendanceSummaryResponse summary =
                    reportCalculationService.calculate(
                            learner,
                            batch,
                            fromDate,
                            toDate);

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
                combinedSummary);
    }

    record BatchReportData(
            List<LearnerReportRow> rows,
            AttendanceSummaryResponse summary) {
    }
}
