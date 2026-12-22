
package com.calibo.attendance.report.service;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.authorization.service.ResourceAuthorizationService;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.batch.mapper.BatchMapper;
import com.calibo.attendance.batch.repository.BatchRepository;
import com.calibo.attendance.common.dto.PageResponse;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.common.exception.ResourceNotFoundException;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.learner.mapper.LearnerMapper;
import com.calibo.attendance.report.dto.LearnerReportRow;
import com.calibo.attendance.settings.service.SystemSettingsReader;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReportSupportService {

    private final AuthorizationService authorizationService;
    private final ResourceAuthorizationService resourceAuthorizationService;
    private final SystemSettingsReader settingsReader;
    private final BatchRepository batchRepository;
    private final BatchMapper batchMapper;
    private final LearnerMapper learnerMapper;

    public ReportSupportService(
            AuthorizationService authorizationService,
            ResourceAuthorizationService resourceAuthorizationService,
            SystemSettingsReader settingsReader,
            BatchRepository batchRepository,
            BatchMapper batchMapper,
            LearnerMapper learnerMapper) {

        this.authorizationService = authorizationService;
        this.resourceAuthorizationService = resourceAuthorizationService;
        this.settingsReader = settingsReader;
        this.batchRepository = batchRepository;
        this.batchMapper = batchMapper;
        this.learnerMapper = learnerMapper;
    }

    public void validatePeriod(
            LocalDate fromDate,
            LocalDate toDate) {

        if (fromDate == null
                || toDate == null
                || fromDate.isAfter(toDate)) {

            throw new BadRequestException(
                    "Invalid report date range");
        }

        if (ChronoUnit.DAYS.between(fromDate, toDate) > 365) {

            throw new BadRequestException(
                    "Report period cannot exceed 366 days");
        }

        if (toDate.isAfter(settingsReader.today())) {

            throw new BadRequestException(
                    "Reports cannot include future attendance");
        }
    }

    public void validatePagination(int page, int size) {

        if (page < 0 || size < 1 || size > 100) {

            throw new BadRequestException(
                    "Invalid pagination parameters");
        }
    }

    Long assignedReportTrainer() {
        authorizationService.requireTrainer();
        authorizationService.requirePermission(Permission.REPORT_READ_ASSIGNED);
        return resourceAuthorizationService.getCurrentTrainerId();
    }

    public Batch requireBatchAccess(
            Long batchId,
            LocalDate fromDate,
            LocalDate toDate) {

        validatePeriod(fromDate, toDate);

        authorizationService.requireAdminOrTrainer();

        if (batchId == null || batchId <= 0) {

            throw new BadRequestException(
                    "Valid batch ID is required");
        }

        if (authorizationService.getCurrentUser().isAdmin()) {

            authorizationService.requirePermission(
                    Permission.REPORT_READ_ALL);

        } else {

            authorizationService.requirePermission(
                    Permission.REPORT_READ_ASSIGNED);

            for (LocalDate date = fromDate;
                 !date.isAfter(toDate);
                 date = date.plusDays(1)) {

                resourceAuthorizationService
                        .requireTrainerBatchAccess(
                                batchId, date);
            }
        }

        return batchRepository.findById(batchId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Batch not found"));
    }

    public void requireIndividualAccess(Long learnerId) {

        if (learnerId == null || learnerId <= 0) {

            throw new BadRequestException(
                    "Invalid learner ID");
        }

        if (authorizationService.getCurrentUser().isAdmin()) {

            authorizationService.requirePermission(
                    Permission.REPORT_READ_ALL);

        } else {

            authorizationService.requireLearner();

            authorizationService.requirePermission(
                    Permission.REPORT_READ_OWN);

            resourceAuthorizationService
                    .requireLearnerOwnership(learnerId);
        }
    }

    public LearnerReportRow toLearnerRow(
            Learner learner,
            Batch batch,
            AttendanceSummaryResponse summary) {

        return new LearnerReportRow(
                learnerMapper.toSummary(learner),
                batch == null
                        ? null
                        : batchMapper.toSummary(batch),
                summary.workingDays(),
                summary.presentDays(),
                summary.absentDays(),
                summary.lateDays(),
                summary.pendingDays(),
                summary.fullDayLeaveDays(),
                summary.halfDayLeaveDays(),
                summary.approvedLeaveDays(),
                summary.eligibleAttendanceDays(),
                summary.attendedDays(),
                summary.attendancePercentage(),
                summary.calculationComplete());
    }

    public <T> PageResponse<T> paginate(
            List<T> records,
            int page,
            int size) {

        validatePagination(page, size);

        PageRequest pageable =
                PageRequest.of(page, size);

        int start = (int) Math.min(
                pageable.getOffset(),
                records.size());

        int end = (int) Math.min(
                (long) start + size,
                records.size());

        return PageResponse.from(
                new PageImpl<>(
                        records.subList(start, end),
                        pageable,
                        records.size()));
    }
}
