
package com.calibo.attendance.leave.service;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.authorization.service.ResourceAuthorizationService;
import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.leave.dto.LeaveBalanceResponse;
import com.calibo.attendance.leave.repository.LeaveApplicationRepository;
import com.calibo.attendance.settings.service.SystemSettingsReader;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class LeaveBalanceService {

    private final LeaveApplicationRepository leaveRepository;
    private final LeaveAttendanceService leaveAttendanceService;
    private final AuthorizationService authorizationService;
    private final ResourceAuthorizationService resourceAuthorizationService;
    private final SystemSettingsReader settingsReader;

    public LeaveBalanceService(
            LeaveApplicationRepository leaveRepository,
            LeaveAttendanceService leaveAttendanceService,
            AuthorizationService authorizationService,
            ResourceAuthorizationService resourceAuthorizationService,
            SystemSettingsReader settingsReader) {

        this.leaveRepository = leaveRepository;
        this.leaveAttendanceService = leaveAttendanceService;
        this.authorizationService = authorizationService;
        this.resourceAuthorizationService = resourceAuthorizationService;
        this.settingsReader = settingsReader;
    }

    public LeaveBalanceResponse getOwnBalance(
            LocalDate fromDate,
            LocalDate toDate) {

        authorizationService.requireLearner();

        authorizationService.requirePermission(
                Permission.LEAVE_BALANCE_READ_OWN);

        Long learnerId =
                resourceAuthorizationService.getCurrentLearnerId();

        LocalDate today = settingsReader.today();

        LocalDate from = fromDate == null
                ? today.withDayOfYear(1)
                : fromDate;

        LocalDate to = toDate == null
                ? today
                : toDate;

        if (to.isBefore(from)
                || to.isAfter(from.plusDays(365))) {

            throw new BadRequestException(
                    "Invalid leave balance date range");
        }

        var applications =
                leaveRepository.findOverlappingLeave(
                        learnerId,
                        List.of(
                                LeaveStatus.APPROVED,
                                LeaveStatus.PENDING),
                        from,
                        to);

        BigDecimal approvedFullDay = BigDecimal.ZERO;
        BigDecimal approvedHalfDay = BigDecimal.ZERO;
        BigDecimal pendingDays = BigDecimal.ZERO;

        long approvedApplications = 0;
        long pendingApplications = 0;

        for (var application : applications) {

            LocalDate effectiveFrom =
                    application.getFromDate().isAfter(from)
                            ? application.getFromDate()
                            : from;

            LocalDate effectiveTo =
                    application.getToDate().isBefore(to)
                            ? application.getToDate()
                            : to;

            int workingDays =
                    leaveAttendanceService.getWorkingDates(
                            learnerId,
                            effectiveFrom,
                            effectiveTo).size();

            BigDecimal leaveDays = application.isHalfDay()
                    ? (workingDays == 0
                            ? BigDecimal.ZERO
                            : new BigDecimal("0.5"))
                    : BigDecimal.valueOf(workingDays);

            if (application.isApproved()) {

                approvedApplications++;

                if (application.isHalfDay()) {

                    approvedHalfDay =
                            approvedHalfDay.add(leaveDays);

                } else {

                    approvedFullDay =
                            approvedFullDay.add(leaveDays);
                }

            } else if (application.isPending()) {

                pendingApplications++;

                pendingDays = pendingDays.add(leaveDays);
            }
        }

        return new LeaveBalanceResponse(
                learnerId,
                from,
                to,
                approvedFullDay,
                approvedHalfDay,
                approvedFullDay.add(approvedHalfDay),
                pendingDays,
                approvedApplications,
                pendingApplications);
    }
}
