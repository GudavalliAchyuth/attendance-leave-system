
package com.calibo.attendance.leave.service;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.authorization.service.ResourceAuthorizationService;

import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.common.exception.BadRequestException;

import com.calibo.attendance.leave.dto.LeaveSummaryResponse;
import com.calibo.attendance.leave.dto.LeaveHistoryRow;
import com.calibo.attendance.leave.entity.LeaveApplication;
import com.calibo.attendance.leave.repository.LeaveApplicationRepository;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class LeaveSummaryService {

    private final LeaveApplicationRepository leaveRepository;
    private final LeaveAttendanceService leaveAttendanceService;
    private final AuthorizationService authorizationService;
    private final ResourceAuthorizationService resourceAuthorizationService;

    public LeaveSummaryService(
            LeaveApplicationRepository leaveRepository,
            LeaveAttendanceService leaveAttendanceService,
            AuthorizationService authorizationService,
            ResourceAuthorizationService resourceAuthorizationService) {

        this.leaveRepository = leaveRepository;
        this.leaveAttendanceService = leaveAttendanceService;
        this.authorizationService = authorizationService;
        this.resourceAuthorizationService =
                resourceAuthorizationService;
    }

    public LeaveSummaryResponse getOverallSummary(
            LocalDate fromDate,
            LocalDate toDate) {

        authorizationService.requireAdmin();

        authorizationService.requirePermission(
                Permission.LEAVE_READ_ALL);

        return calculateSummary(
                null, fromDate, toDate);
    }

    public LeaveSummaryResponse getLearnerSummary(
            Long learnerId,
            LocalDate fromDate,
            LocalDate toDate) {

        requireLearnerSummaryAccess(learnerId);
        return calculateSummary(learnerId, fromDate, toDate);
    }

    private void requireLearnerSummaryAccess(Long learnerId) {
        if (learnerId == null || learnerId <= 0) {

            throw new BadRequestException(
                    "Invalid learner ID");
        }

        if (authorizationService.getCurrentUser().isAdmin()) {

            authorizationService.requirePermission(
                    Permission.LEAVE_READ_ALL);

        } else {

            authorizationService.requireLearner();

            authorizationService.requirePermission(
                    Permission.LEAVE_READ_OWN);

            resourceAuthorizationService
                    .requireLearnerOwnership(learnerId);
        }

    }

    public record ReportLeaves(LeaveSummaryResponse summary, List<LeaveHistoryRow> history) {}

    public ReportLeaves getReportLeaves(Long learnerId, LocalDate fromDate, LocalDate toDate) {
        requireLearnerSummaryAccess(learnerId);
        var applications = applicationsFor(learnerId, fromDate, toDate);
        var history = applications.stream()
                .sorted(java.util.Comparator.comparing(LeaveApplication::getSubmittedAt)
                        .thenComparing(LeaveApplication::getId).reversed())
                .map(a -> new LeaveHistoryRow(a.getId(), a.getLeaveType(), a.getFromDate(),
                        a.getToDate(), a.getStatus(), a.getSubmittedAt()))
                .toList();
        return new ReportLeaves(summarize(applications, fromDate, toDate), history);
    }

    private LeaveSummaryResponse calculateSummary(
            Long learnerId,
            LocalDate fromDate,
            LocalDate toDate) {

        return summarize(applicationsFor(learnerId, fromDate, toDate), fromDate, toDate);
    }

    private List<LeaveApplication> applicationsFor(Long learnerId, LocalDate fromDate, LocalDate toDate) {
        validatePeriod(fromDate, toDate);
        return leaveRepository.searchLeaveApplications(
                        fromDate,
                        toDate,
                        null,
                        learnerId,
                        Pageable.unpaged())
                        .getContent();

    }

    private LeaveSummaryResponse summarize(List<LeaveApplication> applications,
            LocalDate fromDate, LocalDate toDate) {
        long pending = 0;
        long approved = 0;
        long rejected = 0;
        long cancelled = 0;

        long fullDay = 0;
        long halfDay = 0;

        BigDecimal approvedLeaveDays = BigDecimal.ZERO;

        for (LeaveApplication application : applications) {

            if (application.isHalfDay()) {
                halfDay++;
            } else {
                fullDay++;
            }

            switch (application.getStatus()) {

                case PENDING -> pending++;

                case APPROVED -> {

                    approved++;

                    approvedLeaveDays =
                            approvedLeaveDays.add(
                                    calculateApprovedDays(
                                            application,
                                            fromDate,
                                            toDate));
                }

                case REJECTED -> rejected++;

                case CANCELLED -> cancelled++;
            }
        }

        return new LeaveSummaryResponse(
                fromDate,
                toDate,
                applications.size(),
                pending,
                approved,
                rejected,
                cancelled,
                fullDay,
                halfDay,
                approvedLeaveDays);
    }

    private BigDecimal calculateApprovedDays(
            LeaveApplication application,
            LocalDate fromDate,
            LocalDate toDate) {

        LocalDate effectiveFrom =
                application.getFromDate().isAfter(fromDate)
                        ? application.getFromDate()
                        : fromDate;

        LocalDate effectiveTo =
                application.getToDate().isBefore(toDate)
                        ? application.getToDate()
                        : toDate;

        if (effectiveFrom.isAfter(effectiveTo)) {

            return BigDecimal.ZERO;
        }

        long workingDays =
                leaveAttendanceService.getWorkingDates(
                        application.getLearner().getId(),
                        effectiveFrom,
                        effectiveTo)
                        .size();

        if (application.isHalfDay()) {

            return workingDays == 0
                    ? BigDecimal.ZERO
                    : new BigDecimal("0.5");
        }

        return BigDecimal.valueOf(workingDays);
    }

    private void validatePeriod(
            LocalDate fromDate,
            LocalDate toDate) {

        if (fromDate == null
                || toDate == null
                || fromDate.isAfter(toDate)) {

            throw new BadRequestException(
                    "Invalid leave summary period");
        }

        if (ChronoUnit.DAYS.between(
                fromDate, toDate) > 365) {

            throw new BadRequestException(
                    "Leave summary period cannot exceed 366 days");
        }
    }
}
