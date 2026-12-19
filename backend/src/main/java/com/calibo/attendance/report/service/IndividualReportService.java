
package com.calibo.attendance.report.service;

import com.calibo.attendance.assignment.repository.LearnerBatchRepository;

import com.calibo.attendance.attendance.service.AttendanceService;
import com.calibo.attendance.attendance.service.AttendanceSummaryService;

import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.authorization.service.ResourceAuthorizationService;

import com.calibo.attendance.batch.entity.Batch;

import com.calibo.attendance.common.dto.PageResponse;
import com.calibo.attendance.common.exception.ResourceNotFoundException;

import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.learner.mapper.LearnerMapper;
import com.calibo.attendance.learner.repository.LearnerRepository;

import com.calibo.attendance.leave.service.LeaveSummaryService;

import com.calibo.attendance.report.dto.IndividualReportResponse;
import com.calibo.attendance.report.dto.LearnerReportRow;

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
public class IndividualReportService {

    private final ReportSupportService reportSupportService;
    private final ReportCalculationService reportCalculationService;

    private final LearnerRepository learnerRepository;
    private final LearnerBatchRepository learnerBatchRepository;
    private final LearnerMapper learnerMapper;

    private final AttendanceService attendanceService;
    private final AttendanceSummaryService attendanceSummaryService;
    private final LeaveSummaryService leaveSummaryService;

    private final AuthorizationService authorizationService;
    private final ResourceAuthorizationService resourceAuthorizationService;

    private final Clock clock;

    public IndividualReportService(
            ReportSupportService reportSupportService,
            ReportCalculationService reportCalculationService,
            LearnerRepository learnerRepository,
            LearnerBatchRepository learnerBatchRepository,
            LearnerMapper learnerMapper,
            AttendanceService attendanceService,
            AttendanceSummaryService attendanceSummaryService,
            LeaveSummaryService leaveSummaryService,
            AuthorizationService authorizationService,
            ResourceAuthorizationService resourceAuthorizationService,
            Clock clock) {

        this.reportSupportService = reportSupportService;
        this.reportCalculationService = reportCalculationService;

        this.learnerRepository = learnerRepository;
        this.learnerBatchRepository = learnerBatchRepository;
        this.learnerMapper = learnerMapper;

        this.attendanceService = attendanceService;
        this.attendanceSummaryService = attendanceSummaryService;
        this.leaveSummaryService = leaveSummaryService;

        this.authorizationService = authorizationService;
        this.resourceAuthorizationService =
                resourceAuthorizationService;

        this.clock = clock;
    }

    public IndividualReportResponse getIndividualReport(
            Long learnerId,
            LocalDate fromDate,
            LocalDate toDate,
            int page,
            int size) {

        reportSupportService.requireIndividualAccess(
                learnerId);

        reportSupportService.validatePeriod(
                fromDate, toDate);

        reportSupportService.validatePagination(
                page, size);

        Learner learner =
                learnerRepository.findById(learnerId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Learner not found"));

        var attendanceSummary =
                attendanceSummaryService.getLearnerSummary(
                        learnerId,
                        fromDate,
                        toDate);

        var leaves =
                leaveSummaryService.getReportLeaves(
                        learnerId,
                        fromDate,
                        toDate);

        var attendanceRecords =
                attendanceService.getLearnerHistory(
                        learnerId,
                        fromDate,
                        toDate,
                        page,
                        size);

        Map<Long, Batch> batches =
                new TreeMap<>();

        learnerBatchRepository
                .findOverlappingAssignments(
                        learnerId,
                        fromDate,
                        toDate)
                .forEach(assignment ->
                        batches.put(
                                assignment.getBatch().getId(),
                                assignment.getBatch()));

        List<LearnerReportRow> batchBreakdown =
                new ArrayList<>();

        for (Batch batch : batches.values()) {

            var summary =
                    reportCalculationService.calculate(
                            learner,
                            batch,
                            fromDate,
                            toDate);

            batchBreakdown.add(
                    reportSupportService.toLearnerRow(
                            learner,
                            batch,
                            summary));
        }

        return new IndividualReportResponse(
                learnerMapper.toSummary(learner),
                fromDate,
                toDate,
                attendanceSummary,
                leaves.summary(),
                leaves.history(),
                batchBreakdown,
                PageResponse.from(attendanceRecords),
                clock.instant());
    }

    public IndividualReportResponse getOwnReport(
            LocalDate fromDate,
            LocalDate toDate,
            int page,
            int size) {

        authorizationService.requireLearner();

        Long learnerId =
                resourceAuthorizationService
                        .getCurrentLearnerId();

        return getIndividualReport(
                learnerId,
                fromDate,
                toDate,
                page,
                size);
    }
}
