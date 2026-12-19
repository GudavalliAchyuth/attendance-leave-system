
package com.calibo.attendance.trainer.service;

import com.calibo.attendance.assignment.repository.TrainerBatchRepository;
import com.calibo.attendance.assignment.repository.LearnerBatchRepository;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.attendance.service.AttendanceSummaryService;
import com.calibo.attendance.attendance.service.DashboardSummaryService;
import com.calibo.attendance.attendance.service.DailyAttendanceService;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.authorization.service.ResourceAuthorizationService;

import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.common.exception.ResourceNotFoundException;

import com.calibo.attendance.leave.repository.LeaveApplicationRepository;
import com.calibo.attendance.notification.service.NotificationService;
import com.calibo.attendance.settings.service.SystemSettingsReader;

import com.calibo.attendance.trainer.dto.TrainerDashboardResponse;
import com.calibo.attendance.trainer.dto.TrainerBatchOverviewResponse;
import com.calibo.attendance.trainer.entity.Trainer;
import com.calibo.attendance.trainer.mapper.TrainerMapper;
import com.calibo.attendance.trainer.repository.TrainerRepository;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class TrainerDashboardService {

    private final TrainerRepository trainerRepository;
    private final TrainerBatchRepository trainerBatchRepository;
    private final LearnerBatchRepository learnerBatchRepository;
    private final LeaveApplicationRepository leaveRepository;

    private final TrainerMapper trainerMapper;

    private final DailyAttendanceService dailyAttendanceService;
    private final AttendanceSummaryService attendanceSummaryService;
    private final DashboardSummaryService dashboardSummaryService;

    private final NotificationService notificationService;
    private final AuthorizationService authorizationService;
    private final ResourceAuthorizationService resourceAuthorizationService;
    private final SystemSettingsReader settingsReader;
    private final Clock clock;

    public TrainerDashboardService(
            TrainerRepository trainerRepository,
            TrainerBatchRepository trainerBatchRepository,
            LearnerBatchRepository learnerBatchRepository,
            LeaveApplicationRepository leaveRepository,
            TrainerMapper trainerMapper,
            DailyAttendanceService dailyAttendanceService,
            AttendanceSummaryService attendanceSummaryService,
            DashboardSummaryService dashboardSummaryService,
            NotificationService notificationService,
            AuthorizationService authorizationService,
            ResourceAuthorizationService resourceAuthorizationService,
            SystemSettingsReader settingsReader,
            Clock clock) {

        this.trainerRepository = trainerRepository;
        this.trainerBatchRepository = trainerBatchRepository;
        this.learnerBatchRepository = learnerBatchRepository;
        this.leaveRepository = leaveRepository;

        this.trainerMapper = trainerMapper;

        this.dailyAttendanceService = dailyAttendanceService;
        this.attendanceSummaryService = attendanceSummaryService;
        this.dashboardSummaryService = dashboardSummaryService;

        this.notificationService = notificationService;
        this.authorizationService = authorizationService;
        this.resourceAuthorizationService =
                resourceAuthorizationService;

        this.settingsReader = settingsReader;
        this.clock = clock;
    }

    public TrainerDashboardResponse getDashboard() {

        authorizationService.requireTrainer();

        authorizationService.requirePermission(
                Permission.DASHBOARD_TRAINER_READ);

        Long trainerId =
                resourceAuthorizationService.getCurrentTrainerId();

        Trainer trainer = trainerRepository.findById(trainerId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Trainer not found"));

        LocalDate today = settingsReader.today();

        List<Batch> batches =
                trainerBatchRepository
                        .findTrainerAssignmentsOnDate(
                                trainerId, today)
                        .stream()
                        .map(assignment ->
                                assignment.getBatch())
                        .distinct()
                        .toList();

        Set<Long> learnerIds = new HashSet<>();

        List<TrainerBatchOverviewResponse> batchOverviews =
                new ArrayList<>();

        List<AttendanceSummaryResponse> summaries =
                new ArrayList<>();

        long completedBatches = 0;
        long pendingBatches = 0;

        for (Batch batch : batches) {

            Long batchId = batch.getId();

            learnerBatchRepository
                    .findActiveRosterOnDate(batchId, today)
                    .forEach(assignment ->
                            learnerIds.add(
                                    assignment.getLearner().getId()));

            var daily =
                    dailyAttendanceService.getDailyOverview(
                            batchId, today);

            AttendanceSummaryResponse summary =
                    attendanceSummaryService.getBatchSummary(
                            batchId, today, today);

            summaries.add(summary);

            boolean completed =
                    daily.workingDay()
                            && daily.pendingCount() == 0;

            if (daily.workingDay()) {

                if (completed) {
                    completedBatches++;
                } else {
                    pendingBatches++;
                }
            }

            batchOverviews.add(
                    new TrainerBatchOverviewResponse(
                            daily.batch(),
                            today,
                            daily.totalLearners(),
                            daily.presentCount(),
                            daily.absentCount(),
                            daily.lateCount(),
                            daily.onLeaveCount(),
                            daily.pendingCount(),
                            daily.halfDayLeaveCount(),
                            daily.workingDay(),
                            daily.holiday(),
                            completed,
                            daily.markingAllowed(),
                            summary.attendancePercentage()));
        }

        long pendingLeaveApplications = 0;

        if (authorizationService.hasPermission(
                Permission.LEAVE_READ_ASSIGNED)) {

            pendingLeaveApplications =
                    leaveRepository
                            .findTrainerScopedApplications(
                                    trainerId,
                                    LeaveStatus.PENDING,
                                    today,
                                    PageRequest.of(0, 1))
                            .getTotalElements();
        }

        AttendanceSummaryResponse combinedSummary =
                dashboardSummaryService.combine(
                        today,
                        today,
                        summaries);

        return new TrainerDashboardResponse(
                trainerMapper.toSummary(trainer),
                today,
                batches.size(),
                learnerIds.size(),
                completedBatches,
                pendingBatches,
                pendingLeaveApplications,
                settingsReader.isTrainerApprovalEnabled(),
                combinedSummary,
                notificationService.getSummary(),
                batchOverviews,
                clock.instant());
    }
}
