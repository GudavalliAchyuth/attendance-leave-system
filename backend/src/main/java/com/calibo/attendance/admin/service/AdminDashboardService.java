package com.calibo.attendance.admin.service;

import com.calibo.attendance.admin.dto.AdminDashboardResponse;
import com.calibo.attendance.admin.dto.AdminBatchOverviewResponse;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.attendance.service.AttendanceSummaryService;
import com.calibo.attendance.attendance.service.DailyAttendanceService;
import com.calibo.attendance.attendance.service.DashboardSummaryService;

import com.calibo.attendance.assignment.repository.LearnerBatchRepository;
import com.calibo.attendance.assignment.repository.TrainerBatchRepository;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;

import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.batch.repository.BatchRepository;

import com.calibo.attendance.common.enums.BatchStatus;
import com.calibo.attendance.common.enums.LeaveStatus;

import com.calibo.attendance.learner.repository.LearnerRepository;
import com.calibo.attendance.trainer.repository.TrainerRepository;
import com.calibo.attendance.user.repository.UserRepository;

import com.calibo.attendance.leave.dto.LeaveResponse;
import com.calibo.attendance.leave.repository.LeaveApplicationRepository;
import com.calibo.attendance.leave.service.LeaveService;
import com.calibo.attendance.leave.service.LeaveSummaryService;

import com.calibo.attendance.notification.service.NotificationService;
import com.calibo.attendance.settings.service.SystemSettingsReader;

import jakarta.persistence.EntityManager;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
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
public class AdminDashboardService {

    private final UserRepository userRepository;
    private final LearnerRepository learnerRepository;
    private final TrainerRepository trainerRepository;
    private final BatchRepository batchRepository;

    private final LearnerBatchRepository learnerBatchRepository;
    private final TrainerBatchRepository trainerBatchRepository;
    private final LeaveApplicationRepository leaveRepository;

    private final AttendanceSummaryService attendanceSummaryService;
    private final DailyAttendanceService dailyAttendanceService;
    private final DashboardSummaryService dashboardSummaryService;

    private final LeaveService leaveService;
    private final LeaveSummaryService leaveSummaryService;
    private final NotificationService notificationService;

    private final AuthorizationService authorizationService;
    private final SystemSettingsReader settingsReader;

    private final EntityManager entityManager;
    private final Clock clock;

    public AdminDashboardService(
            UserRepository userRepository,
            LearnerRepository learnerRepository,
            TrainerRepository trainerRepository,
            BatchRepository batchRepository,
            LearnerBatchRepository learnerBatchRepository,
            TrainerBatchRepository trainerBatchRepository,
            LeaveApplicationRepository leaveRepository,
            AttendanceSummaryService attendanceSummaryService,
            DailyAttendanceService dailyAttendanceService,
            DashboardSummaryService dashboardSummaryService,
            LeaveService leaveService,
            LeaveSummaryService leaveSummaryService,
            NotificationService notificationService,
            AuthorizationService authorizationService,
            SystemSettingsReader settingsReader,
            EntityManager entityManager,
            Clock clock) {

        this.userRepository = userRepository;
        this.learnerRepository = learnerRepository;
        this.trainerRepository = trainerRepository;
        this.batchRepository = batchRepository;

        this.learnerBatchRepository = learnerBatchRepository;
        this.trainerBatchRepository = trainerBatchRepository;
        this.leaveRepository = leaveRepository;

        this.attendanceSummaryService = attendanceSummaryService;
        this.dailyAttendanceService = dailyAttendanceService;
        this.dashboardSummaryService = dashboardSummaryService;

        this.leaveService = leaveService;
        this.leaveSummaryService = leaveSummaryService;
        this.notificationService = notificationService;

        this.authorizationService = authorizationService;
        this.settingsReader = settingsReader;

        this.entityManager = entityManager;
        this.clock = clock;
    }

    public AdminDashboardResponse getDashboard() {

        // Administrator authorization

        authorizationService.requireAdmin();

        authorizationService.requirePermission(
                Permission.DASHBOARD_ADMIN_READ);

        LocalDate today = settingsReader.today();

        LocalDate monthStart = today.withDayOfMonth(1);

        // User statistics

        long totalUsers = userRepository.count();

        long activeUsers =
                userRepository.countByActive(true);

        long inactiveUsers =
                totalUsers - activeUsers;

        long totalLearners =
                learnerRepository.count();

        long activeLearners =
                learnerRepository.countByUser_Active(true);

        long totalTrainers =
                trainerRepository.count();

        long activeTrainers =
                trainerRepository.countByUser_Active(true);

        // Batch statistics

        long totalBatches =
                batchRepository.count();

        long activeBatches =
                batchRepository.countByStatus(
                        BatchStatus.ACTIVE);

        long completedBatches =
                batchRepository.countByStatus(
                        BatchStatus.COMPLETED);

        long inactiveBatches =
                batchRepository.countByStatus(
                        BatchStatus.INACTIVE);

        List<Batch> batches = batchRepository.findAll();

        Set<Long> assignedLearnerIds = new HashSet<>();

        Set<Long> assignedTrainerIds = new HashSet<>();

        // Attendance analytics collections

        List<AttendanceSummaryResponse> monthlySummaries =
                new ArrayList<>();

        List<AttendanceSummaryResponse> dailySummaries =
                new ArrayList<>();

        List<AdminBatchOverviewResponse> batchOverviews =
                new ArrayList<>();

        long todayEligibleLearners = 0;
        long todayPresent = 0;
        long todayAbsent = 0;
        long todayLate = 0;
        long todayOnLeave = 0;
        long todayPending = 0;

        for (Batch batch : batches) {

            Long batchId = batch.getId();

            // Preserve existing monthly attendance scope

            boolean overlapsMonth =
                    !batch.getStartDate().isAfter(today)
                    && (batch.getEndDate() == null
                        || !batch.getEndDate()
                                .isBefore(monthStart));

            if (overlapsMonth) {

                monthlySummaries.add(
                        attendanceSummaryService.getBatchSummary(
                                batchId,
                                monthStart,
                                today));
            }

            // Identify batches currently operating

            boolean currentBatch =
                    batch.getStatus() == BatchStatus.ACTIVE
                    && !batch.getStartDate().isAfter(today)
                    && (batch.getEndDate() == null
                        || !batch.getEndDate().isBefore(today));

            if (!currentBatch) {
                continue;
            }

            // Assigned learners

            learnerBatchRepository
                    .findActiveRosterOnDate(batchId, today)
                    .forEach(assignment ->
                            assignedLearnerIds.add(
                                    assignment.getLearner()
                                            .getId()));

            // Assigned active trainers

            trainerBatchRepository
                    .findBatchTrainersOnDate(batchId, today)
                    .stream()
                    .filter(assignment ->
                            assignment.getTrainer()
                                    .getUser()
                                    .isActive())
                    .forEach(assignment ->
                            assignedTrainerIds.add(
                                    assignment.getTrainer()
                                            .getId()));

            // Existing daily attendance overview

            var daily =
                    dailyAttendanceService.getDailyOverview(
                            batchId, today);

            AttendanceSummaryResponse dailySummary = null;

            if (daily.workingDay() && !daily.holiday()) {

                // Existing academy-wide daily counts

                todayEligibleLearners +=
                        daily.totalLearners();

                todayPresent += daily.presentCount();

                todayAbsent += daily.absentCount();

                todayLate += daily.lateCount();

                todayOnLeave += daily.onLeaveCount();

                todayPending += daily.pendingCount();

                // Official daily attendance calculation

                dailySummary =
                        attendanceSummaryService.getBatchSummary(
                                batchId,
                                today,
                                today);

                dailySummaries.add(dailySummary);
            }

            // Attendance marking completion

            boolean attendanceCompleted =
                    daily.workingDay()
                            && !daily.holiday()
                            && daily.pendingCount() == 0;

            // Batch-level analytics for administrator visuals

            batchOverviews.add(
                    new AdminBatchOverviewResponse(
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
                            attendanceCompleted,
                            daily.markingAllowed(),
                            dailySummary == null
                                    ? null
                                    : dailySummary.attendancePercentage()));
        }

        // Unassigned users

        long unassignedLearners =
                Math.max(
                        0,
                        activeLearners
                                - assignedLearnerIds.size());

        long unassignedTrainers =
                Math.max(
                        0,
                        activeTrainers
                                - assignedTrainerIds.size());

        // Pending leave requests

        long pendingLeaveApplications =
                leaveRepository.countByStatus(
                        LeaveStatus.PENDING);

        // Existing monthly attendance summary

        AttendanceSummaryResponse attendanceSummary =
                dashboardSummaryService.combine(
                        monthStart,
                        today,
                        monthlySummaries);

        // New weighted daily attendance summary

        AttendanceSummaryResponse todayAttendanceSummary =
                dashboardSummaryService.combine(
                        today,
                        today,
                        dailySummaries);

        // Existing leave summary

        var leaveSummary =
                leaveSummaryService.getOverallSummary(
                        monthStart,
                        today);

        // Existing recent leave applications

        List<LeaveResponse> recentLeaveApplications =
                leaveRepository.findAll(
                        PageRequest.of(
                                0,
                                5,
                                Sort.by(
                                        Sort.Order.desc("submittedAt"),
                                        Sort.Order.desc("id"))))
                        .getContent()
                        .stream()
                        .map(application ->
                                leaveService.getLeave(
                                        application.getId()))
                        .toList();

        // Configured attendance target

        int warningTarget =
                settingsReader.getWarningTarget();

        // Complete administrator dashboard response

        return new AdminDashboardResponse(
                today,
                totalUsers,
                activeUsers,
                inactiveUsers,
                totalLearners,
                activeLearners,
                totalTrainers,
                activeTrainers,
                totalBatches,
                activeBatches,
                completedBatches,
                inactiveBatches,
                unassignedLearners,
                unassignedTrainers,
                todayEligibleLearners,
                todayPresent,
                todayAbsent,
                todayLate,
                todayOnLeave,
                todayPending,
                pendingLeaveApplications,
                attendanceSummary,
                leaveSummary,
                notificationService.getSummary(),
                recentLeaveApplications,
                clock.instant(),
                todayAttendanceSummary,
                batchOverviews,
                warningTarget);
    }
}