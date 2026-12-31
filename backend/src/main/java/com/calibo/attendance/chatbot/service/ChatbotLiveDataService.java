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

import com.calibo.attendance.assignment.service.AssignmentService;
import com.calibo.attendance.learner.service.LearnerCalendarService;
import com.calibo.attendance.holiday.service.HolidayService;
import com.calibo.attendance.settings.service.SystemSettingsReader;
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
    private final com.calibo.attendance.user.service.ProfileService profileService;
    private final com.calibo.attendance.learner.service.LearnerAttendanceHistoryService historyService;

    private final AssignmentService assignmentService;
    private final LearnerCalendarService calendarService;
    private final HolidayService holidayService;
    private final SystemSettingsReader settingsReader;
    private final com.calibo.attendance.report.service.DailyReportService dailyReports;
    private final com.calibo.attendance.report.service.MonthlyReportService monthlyReports;
    private final com.calibo.attendance.report.service.IndividualReportService individualReports;

    public ChatbotLiveDataService(
            AdminDashboardService adminDashboardService,
            TrainerDashboardService trainerDashboardService,
            LearnerDashboardService learnerDashboardService,
            AttendanceSummaryService attendanceSummaryService,
            BatchService batchService,
            NotificationService notificationService,
            AuthorizationService authorizationService,
            LeaveService leaveService,
            ChatbotLeaveQueryService leaveQueryService,
            com.calibo.attendance.user.service.ProfileService profileService,
            com.calibo.attendance.learner.service.LearnerAttendanceHistoryService historyService,
            AssignmentService assignmentService, LearnerCalendarService calendarService,
            HolidayService holidayService, SystemSettingsReader settingsReader,
            com.calibo.attendance.report.service.DailyReportService dailyReports,
            com.calibo.attendance.report.service.MonthlyReportService monthlyReports,
            com.calibo.attendance.report.service.IndividualReportService individualReports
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
        this.profileService = profileService;
        this.historyService = historyService;
        this.assignmentService = assignmentService;
        this.calendarService = calendarService;
        this.holidayService = holidayService;
        this.settingsReader = settingsReader;
        this.dailyReports = dailyReports;
        this.monthlyReports = monthlyReports;
        this.individualReports = individualReports;
    }

    // =========================================
    // Role-based dashboard
    // =========================================

    public Map<String, Object> getDailyReport() { return getDailyReport(null); }

    public Map<String, Object> getDailyReport(String period) { return getDailyReport(period, null); }

    public Map<String, Object> getDailyReport(String period, String batchCode) {
        var today = reportDate(period);
        if (batchCode != null) {
            Long batchId = resolveReportBatch(batchCode, java.time.YearMonth.from(today));
            return dailyProjection(dailyReports.getDailyReport(today, batchId, 0, 1));
        }
        var role = authorizationService.getCurrentUser().role();
        if (role == Role.ADMIN) return dailyProjection(dailyReports.getDailyReport(today, null, 0, 1));
        if (role != Role.TRAINER) throw new ForbiddenException("Daily report access is unavailable.");
        var rows = new java.util.ArrayList<Map<String, Object>>();
        for (var batch : monthlyReports.trainerBatches(java.time.YearMonth.from(today))) {
            try {
                rows.add(dailyProjection(dailyReports.getDailyReport(today, batch.id(), 0, 1)));
            } catch (ForbiddenException ignored) {
                // A monthly assignment does not necessarily include today.
            }
        }
        return data("period", today, "reports", rows);
    }

    private Map<String, Object> dailyProjection(com.calibo.attendance.report.dto.DailyReportResponse r) {
        return data("period", r.reportDate(), "eligibleLearners",r.totalEligibleLearners(),"halfDayLeaveCount",r.halfDayLeaveCount(),"batch", r.batchName(), "presentDays", r.presentCount(),
                "absentDays", r.absentCount(), "lateDays", r.lateCount(), "approvedLeaveDays", r.onLeaveCount(),
                "pendingDays", r.pendingCount(), "attendancePercentage", r.attendancePercentage(),
                "calculationComplete", r.calculationComplete());
    }

    public Map<String, Object> getMonthlyReport() { return getMonthlyReport(null); }

    public Map<String, Object> getMonthlyReport(String period) { return getMonthlyReport(period, null); }

    public Map<String, Object> getMonthlyReport(String period, String batchCode) {
        var month = reportMonth(period);
        if (batchCode != null) {
            Long batchId = resolveReportBatch(batchCode, month);
            return monthlyProjection(monthlyReports.getMonthlyReport(month, batchId, 0, 1));
        }
        var role = authorizationService.getCurrentUser().role();
        if (role == Role.ADMIN) return monthlyProjection(monthlyReports.getMonthlyReport(month, null, 0, 1));
        if (role != Role.TRAINER) throw new ForbiddenException("Monthly report access is unavailable.");
        var rows = new java.util.ArrayList<Map<String, Object>>();
        for (var batch : monthlyReports.trainerBatches(month)) {
            rows.add(monthlyProjection(monthlyReports.getMonthlyReport(month, batch.id(), 0, 1)));
        }
        return data("period", month, "reports", rows);
    }

    private Map<String, Object> monthlyProjection(com.calibo.attendance.report.dto.MonthlyReportResponse r) {
        var result = new LinkedHashMap<String, Object>(attendanceData(r.summary()));
        result.put("period", r.month());
        result.put("batch", r.batchName());
        result.put("averageLearnerAttendance", r.averageLearnerAttendance());
        return result;
    }

    public Map<String, Object> getMyReport() { return getMyReport(null); }

    public Map<String, Object> getMyReport(String period) {
        var month = reportMonth(period);
        var today = settingsReader.today();
        var end = month.equals(java.time.YearMonth.from(today)) ? today : month.atEndOfMonth();
        var report = individualReports.getOwnReport(month.atDay(1), end, 0, 1);
        return attendanceData(report.attendanceSummary());
    }

    private Long resolveReportBatch(String code, java.time.YearMonth month) {
        var role = authorizationService.getCurrentUser().role();
        if (role == Role.ADMIN) {
            var matches = batchService.getBatches(code, null, 0, 100).getContent().stream()
                    .filter(batch -> code.equalsIgnoreCase(batch.batchCode()) || code.equalsIgnoreCase(batch.batchName())).toList();
            if (matches.size() == 1) return matches.get(0).id();
            if (matches.size() > 1) throw new IllegalArgumentException("Multiple batches match. Use a unique batch code.");
            throw new com.calibo.attendance.common.exception.ResourceNotFoundException("Batch code or exact name not found.");
        } else if (role == Role.TRAINER) {
            var matches = monthlyReports.trainerBatches(month).stream()
                    .filter(batch -> code.equalsIgnoreCase(batch.batchCode()) || code.equalsIgnoreCase(batch.batchName())).toList();
            if (matches.size() == 1) return matches.get(0).id();
        }
        throw new ForbiddenException("No unique authorized report batch matches. Use the exact batch code.");
    }

    private java.time.LocalDate reportDate(String period) {
        var today = settingsReader.today();
        if (period == null) return today;
        if (period.equals("yesterday")) return today.minusDays(1);
        try { return java.time.LocalDate.parse(period); }
        catch (java.time.DateTimeException e) {
            throw new IllegalArgumentException("Use YYYY-MM-DD for a daily report.");
        }
    }

    private java.time.YearMonth reportMonth(String period) {
        var month = java.time.YearMonth.from(settingsReader.today());
        if (period == null) return month;
        if (period.equals("last month")) return month.minusMonths(1);
        try { return java.time.YearMonth.parse(period); }
        catch (java.time.DateTimeException e) {
            throw new IllegalArgumentException("Use YYYY-MM for a monthly report.");
        }
    }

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
                "document", application.supportingDocumentAvailable(),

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

    public Map<String, Object> getApplicablePolicies() {
        authorizationService.getCurrentUser();
        return data(
                "warningTarget", settingsReader.getWarningTarget(),
                "correctionWindowDays", settingsReader.getCorrectionWindowDays(),
                "multipleTrainersAllowed", settingsReader.isMultipleTrainersAllowed(),
                "pastDateLeaveAllowed", settingsReader.isPastDateLeaveAllowed(),
                "trainerApprovalEnabled", settingsReader.isTrainerApprovalEnabled(),
                "notificationsEnabled", settingsReader.isNotificationsEnabled(),
                "defaultWorkingDays", settingsReader.getDefaultWorkingDays(),
                "timezone", settingsReader.getTimezone().getId()
        );
    }

    public Map<String, Object> getAssignedLearners() {
        authorizationService.requireTrainer();
        var today = settingsReader.today();
        var rows = batchService.getMyBatches().stream().flatMap(batch ->
                assignmentService.getBatchRoster(batch.id(), today).stream().map(row -> data(
                        "batch", batch.batchName(), "name", row.learner().fullName(),
                        "code", row.learner().learnerCode(), "active", row.learner().active())))
                .toList();
        return data("date", today, "totalAssignments", rows.size(),
                "totalLearners", rows.stream().map(row -> row.get("code")).distinct().count(),
                "records", rows.stream().limit(100).toList());
    }

    public Map<String, Object> getMyCalendar() {
        authorizationService.requireLearner();
        var calendar = calendarService.getOwnCalendar(null);
        return data("month", calendar.month(), "records", calendar.days().stream().map(day -> data(
                "date", day.date(), "batch", day.batchName(), "assigned", day.assigned(),
                "workingDay", day.workingDay(), "holiday", day.holiday(), "holidayName", day.holidayName(),
                "future", day.futureDate(), "attendance", day.attendanceStatus(), "leave", day.leaveStatus())).toList());
    }

    public Map<String,Object> leaveRoster(String question) {
        var role = authorizationService.getCurrentUser().role();
        var window = ChatWindow.parse(question.replaceAll("(?i)page [0-9]+",""), settingsReader.today(), false);
        String q = question.toLowerCase(java.util.Locale.ROOT).replaceAll("\\bcanceled\\b","cancelled");
        if (q.matches("(?s).*\\b(not|except|excluding|batch\\w*|reviewed)\\b.*"))
            throw new IllegalArgumentException();
        if (window.start() == null && (q.contains("is on leave") || q.contains("are on leave")))
            window = new ChatWindow(settingsReader.today(),settingsReader.today());
        var statuses = java.util.Arrays.stream(com.calibo.attendance.common.enums.LeaveStatus.values())
                .filter(s -> q.matches("(?s).*\\b"+s.name().toLowerCase(java.util.Locale.ROOT)+"\\b.*")).toList();
        if (statuses.size() > 1) throw new IllegalArgumentException();
        var status = statuses.isEmpty() ? (q.contains("on leave") ?
                com.calibo.attendance.common.enums.LeaveStatus.APPROVED : null) : statuses.getFirst();
        var codes = java.util.regex.Pattern.compile("\\blrn\\d+\\b").matcher(q);
        String code = codes.find() ? codes.group() : null;
        if (code != null && (role == Role.LEARNER || codes.find())) throw new IllegalArgumentException();
        var pageMatch = java.util.regex.Pattern.compile("\\bpage (\\d+)\\b").matcher(q);
        int page = pageMatch.find() ? Integer.parseInt(pageMatch.group(1)) : 1;
        if (page < 1 || page > 250) throw new IllegalArgumentException();
        boolean submitted = q.contains("submitted") || (q.contains("applied") && !q.contains("leave for "));
        var result = leaveService.chatLeaves(window.start(),window.end(),status,code,page,submitted);
        long people = result.learners();
        var rows = result.rows().stream().map(a -> data(
                "learner",a.learner().fullName(),"code",a.learner().learnerCode(),"from",a.fromDate(),
                "to",a.toDate(),"type",a.leaveType(),"reason",q.matches("(?s).*\\breasons?\\b.*") ? a.reason() : null,"status",a.status(),"applicationId",a.id(),
                "document",a.supportingDocumentAvailable() && leaveService.canDownloadForChat(a.id()))).toList();
        String summary = (submitted ? "Applications submitted during " : "Leave dates overlapping ") + window + " | " + (status == null ? "all statuses" : status)
                + " | " + (code == null ? "all learners in your scope" : code)
                + "\nApplications: " + result.applications() + " | Distinct learners: " + people
                + "\nPage " + page + (result.applications()>page*20 ? " (repeat with page " + (page+1) + " for more)" : "");
        return data("summary",summary,"records",rows);
    }

    public Map<String, Object> getUpcomingHolidays() { return holidays(""); }

    public Map<String, Object> holidays(String question) {
        authorizationService.requirePermission(Permission.HOLIDAY_READ);
        var range = ChatWindow.parse(question,settingsReader.today(),true);
        var today = range.start();
        var end = range.end();
        var holidays = new java.util.LinkedHashMap<Long, com.calibo.attendance.holiday.dto.HolidayResponse>();
        holidayService.getCalendar(null, today, end).holidays().forEach(h -> holidays.put(h.id(), h));
        boolean admin = authorizationService.getCurrentUser().role() == Role.ADMIN;
        if (admin) {
            int page = 0;
            org.springframework.data.domain.Page<com.calibo.attendance.holiday.dto.HolidayResponse> result;
            do {
                result = holidayService.getHolidays(null, null, page++, 100);
                result.getContent().stream().filter(h -> !h.holidayDate().isBefore(today) && !h.holidayDate().isAfter(end))
                        .forEach(h -> holidays.put(h.id(), h));
            } while (result.hasNext());
        } else {
            for (var batch : batchService.getMyBatches()) {
                holidayService.getCalendar(batch.id(), today, end).holidays().forEach(h -> holidays.put(h.id(), h));
            }
        }
        return data("fromDate", today, "toDate", end, "scope", admin ? "All academy holidays" : "Global and current assigned batches",
                "holidayCount", holidays.size(),
                "distinctDates", holidays.values().stream().map(h->h.holidayDate()).distinct().count(),
                "records", holidays.values().stream().sorted(java.util.Comparator.comparing(com.calibo.attendance.holiday.dto.HolidayResponse::holidayDate))
                .map(h -> data("date", h.holidayDate(), "name", h.holidayName(),
                        "scope", h.globalHoliday() ? "Global" : h.batch().batchName())).toList());
    }

    public Map<String, Object> getMyProfile() {
        var profile = profileService.getProfile();
        return data("fullName", profile.fullName(), "username", profile.username(),
                "role", profile.role(), "active", profile.active());
    }

    public Map<String, Object> getMyAttendanceHistory() {
        authorizationService.requireLearner();
        var history = historyService.getOwnHistory(null, null, 0, 100);
        return data("fromDate", history.fromDate(), "toDate", history.toDate(),
                "totalRecords", history.records().totalElements(),
                "hasMore", history.records().hasNext(),
                "records", history.records().content().stream().map(row -> data(
                        "date", row.attendanceDate(), "batch", row.batch().batchName(),
                        "status", row.status(), "leaveFraction", row.leaveFraction())).toList());
    }

    public List<Map<String, Object>> getMyTrainers() {
        authorizationService.requireLearner();
        return batchService.getMyBatches().stream().flatMap(batch ->
                batch.trainers().stream().map(trainer -> data(
                        "batch", batch.batchName(), "fullName", trainer.fullName(),
                        "trainerCode", trainer.trainerCode(), "specialization", trainer.specialization())))
                .toList();
    }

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

    public Map<String, Object> getRecentBatches() {
        authorizationService.requireAdmin();
        // BatchService enforces BATCH_READ and returns newest IDs first.
        var page = batchService.getBatches(null, null, 0, 5);
        var rows = page.getContent().stream().map(batch -> data(
                "batchCode", batch.batchCode(),
                "batchName", batch.batchName(),
                "createdAt", batch.createdAt(),
                "updatedAt", batch.updatedAt()
        )).toList();
        return data("recentBatches", rows, "totalBatches", page.getTotalElements());
    }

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

    public Map<String, Object> getScopedLeaveCount(String status) {
        authorizationService.requireAdminOrTrainer();
        var leaveStatus = com.calibo.attendance.common.enums.LeaveStatus.valueOf(status);
        long count = leaveService.getApplications(null, null, leaveStatus, null, 0, 1)
                .getTotalElements();
        return data("status", leaveStatus.name(), "count", count,
                "role", authorizationService.getCurrentUser().role().name());
    }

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

    public Map<String,Object> learnerDetails(String question) {
        authorizationService.requireAdminOrTrainer();
        var query = LearnerQuestion.parse(question,settingsReader.today());
        var rows = query.attendance() ? monthlyReports.chatLearnerRows(query.month(),query.target())
                : List.<com.calibo.attendance.report.dto.LearnerReportRow>of();
        var people = query.leave() ? leaveService.chatPeople(query.target())
                : List.<LeaveService.ChatPerson>of();
        var ids = new java.util.HashSet<Long>();
        people.forEach(p -> ids.add(p.id()));
        rows.forEach(r -> ids.add(r.learner().id()));
        if (ids.size()>1) return data("clarify",true,"summary","More than one learner matches. Repeat the question using a learner code.");
        if (ids.isEmpty() || (query.leave() && people.isEmpty()) || (query.attendance() && rows.isEmpty()))
            return data("missing",true,"summary","No matching learner in your authorized records for this request. Check the full name, code or month.");
        String code = people.isEmpty() ? rows.getFirst().learner().learnerCode() : people.getFirst().code();
        String name = people.isEmpty() ? rows.getFirst().learner().fullName() : people.getFirst().name();
        var summary = new StringBuilder(name).append(" (").append(code).append(") | ").append(query.month());
        for (var row:rows) {
            summary.append("\n").append(row.batch().batchCode()).append(" | Attendance ")
                .append(row.attendancePercentage()==null ? "N/A" : row.attendancePercentage()+"%")
                .append(" | Present ").append(row.presentDays()).append(" | Absent ").append(row.absentDays())
                .append(" | Late ").append(row.lateDays()).append(" | Pending ").append(row.pendingDays())
                .append(" | Approved leave days ").append(row.approvedLeaveDays());
            if (!row.calculationComplete()) summary.append(" (provisional)");
        }
        var records = new java.util.ArrayList<Map<String,Object>>();
        if (query.leave()) {
            var status = query.status()==null ? null : com.calibo.attendance.common.enums.LeaveStatus.valueOf(query.status());
            var result=leaveService.chatLeaves(query.month().atDay(1),query.month().atEndOfMonth(),status,
                    code.toLowerCase(java.util.Locale.ROOT),1,false);
            summary.append("\nLeave applications overlapping selected month (").append(status==null?"all statuses":status)
                    .append(") ").append(result.applications());
            if (result.applications()>20) summary.append(" | Showing latest 20. See Leave Management for more.");
            for (var a:result.rows()) {
                if (!people.getFirst().id().equals(a.learner().id())) throw new ForbiddenException("Learner mismatch");
                records.add(data("applicationId",a.id(),"learner",name,"code",code,"from",a.fromDate(),"to",a.toDate(),
                        "type",a.leaveType(),"status",a.status(),"reason",query.reasons()?a.reason():null,
                        "document",a.supportingDocumentAvailable() && leaveService.canDownloadForChat(a.id())));
            }
        }
        return data("summary",summary.toString(),"records",records,"learnerCode",code,"month",query.month().toString(),
                "topic",query.attendance() ? (query.leave()?"attendance and leave":"attendance") :
                    (query.status()==null?"leave":query.status()+" leave"));
    }


}
