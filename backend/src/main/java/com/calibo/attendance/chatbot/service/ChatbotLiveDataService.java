package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.admin.service.AdminDashboardService;
import com.calibo.attendance.trainer.service.TrainerDashboardService;
import com.calibo.attendance.learner.service.LearnerDashboardService;
import com.calibo.attendance.attendance.service.AttendanceSummaryService;
import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import com.calibo.attendance.leave.dto.LeaveBalanceResponse;
import com.calibo.attendance.leave.dto.LeaveResponse;
import com.calibo.attendance.batch.service.BatchService;
import com.calibo.attendance.notification.service.NotificationService;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.ForbiddenException;
import com.calibo.attendance.leave.service.LeaveService;

import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ChatbotLiveDataService {

    private final AdminDashboardService adminDashboardService;
    private final TrainerDashboardService trainerDashboardService;
    private final LearnerDashboardService learnerDashboardService;
    private final AttendanceSummaryService attendanceSummaryService;
    private final BatchService batchService;
    private final NotificationService notificationService;
    private final AuthorizationService authorizationService;
    private final LeaveService leaveService;
    private final ChatbotLeaveQueryService leaveQueryService;

    public ChatbotLiveDataService(
            AdminDashboardService adminDashboardService,
            TrainerDashboardService trainerDashboardService,
            LearnerDashboardService learnerDashboardService,
            AttendanceSummaryService attendanceSummaryService,
            BatchService batchService,
            NotificationService notificationService,
            AuthorizationService authorizationService,
            LeaveService leaveService,
            ChatbotLeaveQueryService leaveQueryService
    ) {

        this.adminDashboardService =
                adminDashboardService;

        this.trainerDashboardService =
                trainerDashboardService;

        this.learnerDashboardService =
                learnerDashboardService;

        this.attendanceSummaryService =
                attendanceSummaryService;

        this.batchService = batchService;

        this.notificationService =
                notificationService;

        this.authorizationService =
                authorizationService;

        this.leaveService = leaveService;

        this.leaveQueryService = leaveQueryService;
    }

    // =========================================
    // Role-based dashboard
    // =========================================

    public Map<String, Object> getMyDashboard() {

        Role role = authorizationService
                .getCurrentUser()
                .role();

        return switch (role) {

            case ADMIN -> getAcademyOverview();

            case TRAINER -> {

                var dashboard =
                        trainerDashboardService.getDashboard();

                yield data(
                        "role", "TRAINER",
                        "dashboardDate", dashboard.dashboardDate(),
                        "assignedBatchCount", dashboard.assignedBatchCount(),
                        "assignedLearnerCount", dashboard.assignedLearnerCount(),
                        "completedAttendanceBatches",
                        dashboard.completedAttendanceBatches(),
                        "pendingAttendanceBatches",
                        dashboard.pendingAttendanceBatches(),
                        "pendingLeaveApplications",
                        dashboard.pendingLeaveApplications(),
                        "leaveApprovalEnabled",
                        dashboard.leaveApprovalEnabled(),
                        "attendanceSummary",
                        attendanceData(dashboard.attendanceSummary())
                );
            }

            case LEARNER -> {

                var dashboard =
                        learnerDashboardService.getDashboard();

                yield data(
                        "role", "LEARNER",
                        "dashboardDate", dashboard.dashboardDate(),
                        "attendanceSummary",
                        attendanceData(dashboard.attendanceSummary()),
                        "leaveBalance",
                        leaveData(dashboard.leaveBalance()),
                        "pendingLeaveApplications",
                        dashboard.pendingLeaveApplications()
                );
            }

            default -> throw new ForbiddenException(
                    "Dashboard access is unavailable."
            );
        };
    }

    // =========================================
    // Learner attendance
    // =========================================

    public Map<String, Object> getMyAttendanceSummary() {

        authorizationService.requireLearner();

        var dashboard =
                learnerDashboardService.getDashboard();

        return attendanceData(
                dashboard.attendanceSummary()
        );
    }

    public Map<String, Object> getTodayAttendance() {

        authorizationService.requireLearner();

        var dashboard =
                learnerDashboardService.getDashboard();

        var date = dashboard.dashboardDate();

        var summary =
                attendanceSummaryService.getOwnSummary(
                        date,
                        date
                );

        return data(
                "date", date,
                "attendanceRecordAvailable",
                dashboard.todayAttendance() != null,
                "attendanceSummary",
                attendanceData(summary)
        );
    }

    // =========================================
    // Learner leave balance
    // =========================================

    public Map<String, Object> getMyLeaveBalance() {

        authorizationService.requireLearner();

        var dashboard =
                learnerDashboardService.getDashboard();

        return leaveData(dashboard.leaveBalance());
    }

    // =========================================
    // Personal leave application history
    // =========================================

    public Map<String, Object> getMyLeaveApplications() {

        return getMyLeaveApplications(null);
    }

    // =========================================
    // Filtered personal leave applications
    // =========================================

    public Map<String, Object> getMyLeaveApplications(
            String question
    ) {

        authorizationService.requireLearner();

        var query = leaveQueryService.parse(question);

        var page = query.hasFilters()

                ? leaveService.searchOwnApplications(
                        query.fromDate(),
                        query.toDate(),
                        query.status(),
                        0,
                        10
                )

                : leaveService.getOwnApplications(
                        0,
                        10
                );

        List<Map<String, Object>> applications =
                page.getContent()
                        .stream()
                        .map(this::leaveApplicationData)
                        .toList();

        return data(

                "totalApplications",
                page.getTotalElements(),

                "returnedApplications",
                applications.size(),

                "hasMore",
                page.hasNext(),

                "filtered",
                query.hasFilters(),

                "dateFilterApplied",
                query.hasDateFilter(),

                "filterFromDate",
                query.fromDate(),

                "filterToDate",
                query.toDate(),

                "filterStatus",
                query.status(),

                "inferredYear",
                query.inferredYear(),

                "latestApplication",
                applications.isEmpty()
                        ? null
                        : applications.getFirst(),

                "applications",
                applications
        );
    }

    // =========================================
    // Secure individual leave application retrieval
    // =========================================

    public Map<String, Object> getMyLeaveApplicationById(
            Long applicationId
    ) {

        authorizationService.requireLearner();

        authorizationService.requirePermission(
                Permission.LEAVE_READ_OWN
        );

        if (applicationId == null || applicationId <= 0) {

            throw new IllegalArgumentException(
                    "Invalid leave application reference."
            );
        }

        // Existing LeaveService must enforce
        // resource-level ownership authorization.

        LeaveResponse application =
                leaveService.getLeave(applicationId);

        if (application == null) {

            throw new ForbiddenException(
                    "Leave application is unavailable."
            );
        }

        Map<String, Object> record =
                leaveApplicationData(application);

        return data(

                "totalApplications", 1,

                "returnedApplications", 1,

                "hasMore", false,

                "filtered", true,

                "recordSpecific", true,

                "dateFilterApplied", false,

                "filterFromDate", application.fromDate(),

                "filterToDate", application.toDate(),

                "filterStatus", null,

                "inferredYear", false,

                "selectedApplicationId", application.id(),

                "latestApplication", record,

                "applications", List.of(record)
        );
    }

    // =========================================
    // Safe leave application projection
    // =========================================

    private Map<String, Object> leaveApplicationData(
            LeaveResponse application
    ) {

        var approval = application.approval();

        return data(

                "applicationId",
                application.id(),

                "leaveType",
                application.leaveType(),

                "fromDate",
                application.fromDate(),

                "toDate",
                application.toDate(),

                "requestedLeaveDays",
                application.requestedLeaveDays(),

                "status",
                application.status(),

                "submittedAt",
                application.submittedAt(),

                "reviewedAt",
                approval == null
                        ? null
                        : approval.reviewedAt(),

                "reviewRemarks",
                approval == null
                        ? null
                        : approval.remarks()
        );
    }

    // =========================================
    // Assigned batches
    // =========================================

    public List<Map<String, Object>> getMyBatches() {

        authorizationService.requireAnyRole(
                Role.TRAINER,
                Role.LEARNER
        );

        return batchService.getMyBatches()
                .stream()
                .map(batch -> data(
                        "batchCode", batch.batchCode(),
                        "batchName", batch.batchName(),
                        "courseName", batch.courseName(),
                        "startDate", batch.startDate(),
                        "endDate", batch.endDate(),
                        "status", batch.status()
                ))
                .toList();
    }

    // =========================================
    // Personal notifications
    // =========================================

    public Map<String, Object> getMyNotifications() {

        var summary = notificationService.getSummary();

        return data(
                "totalNotifications",
                summary.totalNotifications(),
                "unreadNotifications",
                summary.unreadNotifications(),
                "readNotifications",
                summary.readNotifications(),
                "hasUnreadNotifications",
                summary.hasUnreadNotifications()
        );
    }

    // =========================================
    // Academy overview
    // =========================================

    public Map<String, Object> getAcademyOverview() {

        authorizationService.requireAdmin();

        var dashboard =
                adminDashboardService.getDashboard();

        return data(
                "role", "ADMIN",
                "dashboardDate", dashboard.dashboardDate(),
                "totalUsers", dashboard.totalUsers(),
                "activeUsers", dashboard.activeUsers(),
                "inactiveUsers", dashboard.inactiveUsers(),
                "totalLearners", dashboard.totalLearners(),
                "activeLearners", dashboard.activeLearners(),
                "totalTrainers", dashboard.totalTrainers(),
                "activeTrainers", dashboard.activeTrainers(),
                "totalBatches", dashboard.totalBatches(),
                "activeBatches", dashboard.activeBatches(),
                "completedBatches", dashboard.completedBatches(),
                "inactiveBatches", dashboard.inactiveBatches(),
                "unassignedLearners", dashboard.unassignedLearners(),
                "unassignedTrainers", dashboard.unassignedTrainers(),
                "todayEligibleLearners", dashboard.todayEligibleLearners(),
                "todayPresent", dashboard.todayPresent(),
                "todayAbsent", dashboard.todayAbsent(),
                "todayLate", dashboard.todayLate(),
                "todayOnLeave", dashboard.todayOnLeave(),
                "todayPending", dashboard.todayPending(),
                "pendingLeaveApplications",
                dashboard.pendingLeaveApplications(),
                "attendanceSummary",
                attendanceData(dashboard.attendanceSummary())
        );
    }

    // =========================================
    // Unassigned users
    // =========================================

    public Map<String, Object> getUnassignedLearners() {

        authorizationService.requireAdmin();

        var dashboard =
                adminDashboardService.getDashboard();

        return data(
                "dashboardDate", dashboard.dashboardDate(),
                "unassignedLearners", dashboard.unassignedLearners()
        );
    }

    public Map<String, Object> getUnassignedTrainers() {

        authorizationService.requireAdmin();

        var dashboard =
                adminDashboardService.getDashboard();

        return data(
                "dashboardDate", dashboard.dashboardDate(),
                "unassignedTrainers", dashboard.unassignedTrainers()
        );
    }

    // =========================================
    // Role-scoped pending leave applications
    // =========================================

    public Map<String, Object> getPendingLeaveApplications() {

        Role role = authorizationService
                .getCurrentUser()
                .role();

        long pending = switch (role) {

            case ADMIN ->
                    adminDashboardService
                            .getDashboard()
                            .pendingLeaveApplications();

            case TRAINER ->
                    trainerDashboardService
                            .getDashboard()
                            .pendingLeaveApplications();

            case LEARNER ->
                    learnerDashboardService
                            .getDashboard()
                            .pendingLeaveApplications();

            default -> throw new ForbiddenException(
                    "Leave information is unavailable."
            );
        };

        return data(
                "role", role.name(),
                "pendingLeaveApplications", pending
        );
    }

    // =========================================
    // Safe attendance projection
    // =========================================

    private Map<String, Object> attendanceData(
            AttendanceSummaryResponse summary
    ) {

        if (summary == null) {
            return data("available", false);
        }

        return data(
                "available", true,
                "fromDate", summary.fromDate(),
                "toDate", summary.toDate(),
                "workingDays", summary.workingDays(),
                "holidayDays", summary.holidayDays(),
                "nonWorkingDays", summary.nonWorkingDays(),
                "presentDays", summary.presentDays(),
                "absentDays", summary.absentDays(),
                "lateDays", summary.lateDays(),
                "pendingDays", summary.pendingDays(),
                "fullDayLeaveDays", summary.fullDayLeaveDays(),
                "halfDayLeaveDays", summary.halfDayLeaveDays(),
                "approvedLeaveDays", summary.approvedLeaveDays(),
                "eligibleAttendanceDays",
                summary.eligibleAttendanceDays(),
                "attendedDays", summary.attendedDays(),
                "absentEquivalentDays",
                summary.absentEquivalentDays(),
                "pendingEquivalentDays",
                summary.pendingEquivalentDays(),
                "attendancePercentage",
                summary.attendancePercentage(),
                "calculationComplete",
                summary.calculationComplete()
        );
    }

    // =========================================
    // Safe leave projection
    // =========================================

    private Map<String, Object> leaveData(
            LeaveBalanceResponse balance
    ) {

        if (balance == null) {
            return data("available", false);
        }

        return data(
                "available", true,
                "fromDate", balance.fromDate(),
                "toDate", balance.toDate(),
                "approvedFullDayLeave",
                balance.approvedFullDayLeave(),
                "approvedHalfDayLeave",
                balance.approvedHalfDayLeave(),
                "totalApprovedLeave",
                balance.totalApprovedLeave(),
                "totalPendingLeave",
                balance.totalPendingLeave(),
                "approvedApplications",
                balance.approvedApplications(),
                "pendingApplications",
                balance.pendingApplications()
        );
    }

    // =========================================
    // Null-safe response construction
    // =========================================

    private Map<String, Object> data(Object... entries) {

        Map<String, Object> result =
                new LinkedHashMap<>();

        for (int i = 0; i < entries.length; i += 2) {

            result.put(
                    (String) entries[i],
                    entries[i + 1]
            );
        }

        return result;
    }
}