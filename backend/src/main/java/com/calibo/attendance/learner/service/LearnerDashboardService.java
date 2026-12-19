
package com.calibo.attendance.learner.service;

import com.calibo.attendance.assignment.repository.LearnerBatchRepository;
import com.calibo.attendance.attendance.dto.AttendanceResponse;
import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.attendance.mapper.AttendanceMapper;
import com.calibo.attendance.attendance.repository.AttendanceRepository;
import com.calibo.attendance.attendance.service.AttendanceService;
import com.calibo.attendance.attendance.service.AttendanceSummaryService;
import com.calibo.attendance.attendance.service.WorkingDayService;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.authorization.service.ResourceAuthorizationService;

import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.batch.mapper.BatchMapper;

import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.common.exception.ResourceNotFoundException;

import com.calibo.attendance.learner.dto.LearnerDashboardResponse;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.learner.mapper.LearnerMapper;
import com.calibo.attendance.learner.repository.LearnerRepository;

import com.calibo.attendance.leave.dto.LeaveBalanceResponse;
import com.calibo.attendance.leave.dto.LeaveResponse;
import com.calibo.attendance.leave.service.LeaveBalanceService;
import com.calibo.attendance.leave.service.LeaveService;
import com.calibo.attendance.leave.repository.LeaveApplicationRepository;

import com.calibo.attendance.notification.service.NotificationService;
import com.calibo.attendance.settings.service.SystemSettingsReader;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class LearnerDashboardService {

    private final LearnerRepository learnerRepository;
    private final LearnerBatchRepository learnerBatchRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveApplicationRepository leaveRepository;

    private final LearnerMapper learnerMapper;
    private final BatchMapper batchMapper;
    private final AttendanceMapper attendanceMapper;

    private final AttendanceService attendanceService;
    private final AttendanceSummaryService attendanceSummaryService;
    private final WorkingDayService workingDayService;

    private final LeaveService leaveService;
    private final LeaveBalanceService leaveBalanceService;
    private final NotificationService notificationService;

    private final AuthorizationService authorizationService;
    private final ResourceAuthorizationService resourceAuthorizationService;
    private final SystemSettingsReader settingsReader;

    private final Clock clock;

    public LearnerDashboardService(
            LearnerRepository learnerRepository,
            LearnerBatchRepository learnerBatchRepository,
            AttendanceRepository attendanceRepository,
            LeaveApplicationRepository leaveRepository,
            LearnerMapper learnerMapper,
            BatchMapper batchMapper,
            AttendanceMapper attendanceMapper,
            AttendanceService attendanceService,
            AttendanceSummaryService attendanceSummaryService,
            WorkingDayService workingDayService,
            LeaveService leaveService,
            LeaveBalanceService leaveBalanceService,
            NotificationService notificationService,
            AuthorizationService authorizationService,
            ResourceAuthorizationService resourceAuthorizationService,
            SystemSettingsReader settingsReader,
            Clock clock) {

        this.learnerRepository = learnerRepository;
        this.learnerBatchRepository = learnerBatchRepository;
        this.attendanceRepository = attendanceRepository;
        this.leaveRepository = leaveRepository;

        this.learnerMapper = learnerMapper;
        this.batchMapper = batchMapper;
        this.attendanceMapper = attendanceMapper;

        this.attendanceService = attendanceService;
        this.attendanceSummaryService = attendanceSummaryService;
        this.workingDayService = workingDayService;

        this.leaveService = leaveService;
        this.leaveBalanceService = leaveBalanceService;
        this.notificationService = notificationService;

        this.authorizationService = authorizationService;
        this.resourceAuthorizationService =
                resourceAuthorizationService;

        this.settingsReader = settingsReader;
        this.clock = clock;
    }

    public LearnerDashboardResponse getDashboard() {

        authorizationService.requireLearner();

        authorizationService.requirePermission(
                Permission.DASHBOARD_LEARNER_READ);

        Long learnerId =
                resourceAuthorizationService.getCurrentLearnerId();

        Learner learner = learnerRepository.findById(learnerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Learner not found"));

        LocalDate today = settingsReader.today();

        LocalDate monthStart = today.withDayOfMonth(1);

        Batch currentBatch = learnerBatchRepository
                .findAssignmentOnDate(learnerId, today)
                .map(assignment -> assignment.getBatch())
                .orElse(null);

        AttendanceResponse todayAttendance =
                getTodayAttendance(
                        learner,
                        currentBatch,
                        today);

        AttendanceSummaryResponse attendanceSummary =
                attendanceSummaryService.getOwnSummary(
                        monthStart,
                        today);

        LeaveBalanceResponse leaveBalance =
                leaveBalanceService.getOwnBalance(
                        today.withDayOfYear(1),
                        today);

        long pendingLeaveApplications =
                leaveRepository.countByLearner_IdAndStatus(
                        learnerId,
                        LeaveStatus.PENDING);

        List<LeaveResponse> recentLeaveApplications =
                leaveService.getOwnApplications(0, 5)
                        .getContent();

        List<AttendanceResponse> recentAttendance =
                attendanceService.getOwnHistory(
                                today.minusDays(30),
                                today,
                                0,
                                5)
                        .getContent();

        return new LearnerDashboardResponse(
                learnerMapper.toSummary(learner),

                currentBatch == null
                        ? null
                        : batchMapper.toSummary(currentBatch),

                today,
                todayAttendance,
                attendanceSummary,
                leaveBalance,
                notificationService.getSummary(),
                pendingLeaveApplications,
                recentLeaveApplications,
                recentAttendance,
                clock.instant());
    }

    private AttendanceResponse getTodayAttendance(
            Learner learner,
            Batch batch,
            LocalDate today) {

        if (batch == null
                || !workingDayService.isWorkingDay(batch, today)) {

            return null;
        }

        boolean pendingLeave =
                !leaveRepository.findOverlappingLeave(
                        learner.getId(),
                        List.of(LeaveStatus.PENDING),
                        today,
                        today)
                        .isEmpty();

        if (pendingLeave) {

            return attendanceMapper.toPendingResponse(
                    learner,
                    batch,
                    today);
        }

        return attendanceRepository
                .findByLearner_IdAndBatch_IdAndAttendanceDate(
                        learner.getId(),
                        batch.getId(),
                        today)
                .map(attendanceMapper::toResponse)
                .orElseGet(() ->
                        attendanceMapper.toPendingResponse(
                                learner,
                                batch,
                                today));
    }
}
