package com.calibo.attendance.integration;

import com.calibo.attendance.auth.security.CustomUserDetails;
import com.calibo.attendance.auth.service.JwtService;
import com.calibo.attendance.auth.security.CustomJwtAuthenticationConverter;

import com.calibo.attendance.report.dto.*;
import com.calibo.attendance.report.service.ReportExportService;
import com.calibo.attendance.assignment.entity.LearnerBatch;
import com.calibo.attendance.assignment.entity.TrainerBatch;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.trainer.entity.Trainer;
import com.calibo.attendance.settings.service.SystemSettingsReader;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.ForbiddenException;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.user.entity.User;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.calibo.attendance.attendance.entity.Attendance;
import com.calibo.attendance.common.enums.AttendanceStatus;
import com.calibo.attendance.report.service.MonthlyReportService;
import java.time.YearMonth;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK
)
@ActiveProfiles("test")
@Transactional
class TrainerMonthlyReportIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired private JwtService jwtService;
    @Autowired private JwtDecoder jwtDecoder;
    @Autowired private CustomJwtAuthenticationConverter jwtConverter;
    @Autowired private SystemSettingsReader settings;
    @Autowired private ReportExportService exports;
    @Autowired private MonthlyReportService reports;
    @Autowired private com.calibo.attendance.attendance.service.WorkingDayService workingDays;

    private YearMonth month;
    private User admin;
    private Batch batch;
    private Trainer trainer;
    private Learner visible;
    private Learner excluded;
    private LocalDate first;
    private LocalDate last;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        assertEquals("attendance_test_db", entityManager.createNativeQuery(
                "SELECT current_database()").getSingleResult());
        month = YearMonth.from(settings.today()).minusMonths(1);
        var start = month.atDay(1);
        var end = month.atEndOfMonth();
        admin = createUser(Role.ADMIN);
        var instructor = createUser(Role.TRAINER);
        trainer = persist(new Trainer(instructor, "TR" + instructor.getId(), "Java", start));
        batch = persist(new Batch("QA" + admin.getId(), "Monthly report", "Java", start,
                end, new Short[]{1,2,3,4,5}, admin));
        var days = start.datesUntil(end).filter(d -> workingDays.isWorkingDay(batch, d)).toList();
        first = days.get(2);
        last = days.get(10);
        persist(new TrainerBatch(trainer, batch, first, first.plusDays(1), admin));
        persist(new TrainerBatch(trainer, batch, last.minusDays(1), last, admin));
        visible = createLearner(createUser(Role.LEARNER));
        excluded = createLearner(createUser(Role.LEARNER));
        persist(new LearnerBatch(visible, batch, start, end, admin));
        persist(new LearnerBatch(excluded, batch, days.get(5), days.get(7), admin));
        for (var day : java.util.List.of(first, days.get(6), last)) {
            var mark = new Attendance(visible, batch, day);
            mark.markAttendance(day.equals(days.get(6)) ? AttendanceStatus.ABSENT
                    : AttendanceStatus.PRESENT, admin, null);
            persist(mark);
        }
        authenticate(instructor);
    }

    @AfterEach
    void clearAuthentication() {

        SecurityContextHolder.clearContext();
    }

    private <T> T persist(T entity) {

        entityManager.persist(entity);
        entityManager.flush();

        return entity;
    }

    private User createUser(Role role) {

        String suffix = UUID.randomUUID()
                .toString()
                .replace("-", "");

        return persist(new User(
                "test_" + suffix,
                suffix + "@example.test",
                "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                "Report Test User",
                null,
                role
        ));
    }

    private Learner createLearner(User user) {

        return persist(new Learner(
                user,
                "TEST-LRN-" + user.getId(),
                "Test Institution",
                month.atDay(1)
        ));
    }

    private void authenticate(User user) {

        String token =
                jwtService.generateAccessToken(
                        new CustomUserDetails(user)
                );

        var jwt = jwtDecoder.decode(token);

        var authentication =
                jwtConverter.convert(jwt);

        assertNotNull(authentication);

        var context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);

        SecurityContextHolder.setContext(context);
    }


    private byte[] download(YearMonth selected, ReportExportFormat format) {
        var filters = new ReportFilterRequest(selected.atDay(1), selected.atEndOfMonth(),
                batch.getId(), null, null, null);
        return exports.exportReport(new ReportExportRequest(ReportType.MONTHLY, format, filters)).content();
    }

    @Test
    void learnerCanExportOwnCsvAndExcel() throws Exception {
        authenticate(visible.getUser());
        var filters = new ReportFilterRequest(month.atDay(1), month.atEndOfMonth(),
                null, visible.getId(), null, null);
        var csv = new String(exports.exportReport(new ReportExportRequest(
                ReportType.INDIVIDUAL, ReportExportFormat.CSV, filters)).content(),
                java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(csv.contains(visible.getLearnerCode()));
        assertFalse(csv.contains(excluded.getLearnerCode()));
        try (var book = new org.apache.poi.xssf.usermodel.XSSFWorkbook(
                new java.io.ByteArrayInputStream(exports.exportReport(new ReportExportRequest(
                        ReportType.INDIVIDUAL, ReportExportFormat.EXCEL, filters)).content()))) {
            assertEquals(visible.getLearnerCode(), book.getSheetAt(0).getRow(1).getCell(0).getStringCellValue());
        }
    }

    @Test
    void learnerCannotExportOtherLearnerOrAggregateReports() {
        authenticate(visible.getUser());
        for (var format : ReportExportFormat.values()) {
            var other = new ReportFilterRequest(month.atDay(1), month.atEndOfMonth(),
                    null, excluded.getId(), null, null);
            assertThrows(ForbiddenException.class, () -> exports.exportReport(
                    new ReportExportRequest(ReportType.INDIVIDUAL, format, other)));
            for (var type : java.util.List.of(ReportType.DAILY, ReportType.MONTHLY, ReportType.BATCH)) {
                var filters = new ReportFilterRequest(month.atDay(1),
                        type == ReportType.DAILY ? month.atDay(1) : month.atEndOfMonth(),
                        batch.getId(), null, null, null);
                assertThrows(ForbiddenException.class, () -> exports.exportReport(
                        new ReportExportRequest(type, format, filters)));
            }
        }
    }

    @Test
    void reportsOnlyAssignedDatesAndDeduplicatesLearners() {
        var choices = reports.trainerBatches(month);
        assertEquals(1, choices.size());
        assertEquals(batch.getId(), choices.getFirst().id());
        var report = reports.getMonthlyReport(month, batch.getId(), 0, 10);
        assertEquals(java.util.List.of(new ReportPeriod(first, first.plusDays(1)),
                new ReportPeriod(last.minusDays(1), last)), report.assignmentPeriods());
        assertEquals(1, report.totalLearners());
        var row = report.learners().content().getFirst();
        assertEquals(visible.getLearnerCode(), row.learner().learnerCode());
        assertEquals(2, row.presentDays());
        assertEquals(0, row.absentDays());
        assertEquals(2, report.summary().presentDays());
    }

    @Test
    void downloadsMatchTrainerScope() throws Exception {
        var csv = new String(download(month, ReportExportFormat.CSV), java.nio.charset.StandardCharsets.UTF_8);
        var dates = first + " to " + first.plusDays(1) + ", " + last.minusDays(1) + " to " + last;
        assertTrue(csv.contains(dates));
        assertTrue(csv.contains(visible.getLearnerCode()));
        assertFalse(csv.contains(excluded.getLearnerCode()));
        try (var book = new org.apache.poi.xssf.usermodel.XSSFWorkbook(
                new java.io.ByteArrayInputStream(download(month, ReportExportFormat.EXCEL)))) {
            var sheet = book.getSheetAt(0);
            assertEquals(1, sheet.getLastRowNum());
            var row = sheet.getRow(1);
            assertEquals(visible.getLearnerCode(), row.getCell(0).getStringCellValue());
            assertEquals(2.0, row.getCell(5).getNumericCellValue());
            assertEquals(0.0, row.getCell(6).getNumericCellValue());
            assertEquals(dates, row.getCell(row.getLastCellNum() - 1).getStringCellValue());
        }
    }

    @Test
    void deniesUnassignedMonth() {
        var prior = month.minusMonths(1);
        assertTrue(reports.trainerBatches(prior).isEmpty());
        assertThrows(ForbiddenException.class, () -> reports.getMonthlyReport(prior, batch.getId(), 0, 10));
        assertThrows(ForbiddenException.class, () -> download(prior, ReportExportFormat.CSV));
        assertThrows(ForbiddenException.class, () -> download(prior, ReportExportFormat.EXCEL));
    }

    @Test
    void currentMonthStopsToday() {
        var today = settings.today();
        var current = YearMonth.from(today);
        var ongoing = persist(new Batch("NOW" + admin.getId(), "Current report", "Java",
                current.atDay(1), today.plusMonths(1), new Short[]{1,2,3,4,5}, admin));
        persist(new TrainerBatch(trainer, ongoing, today, null, admin));
        var report = reports.getMonthlyReport(current, ongoing.getId(), 0, 10);
        assertEquals(java.util.List.of(new ReportPeriod(today, today)), report.assignmentPeriods());
    }

    @Test
    void anotherTrainerCannotDownloadThisBatch() {
        var other = createUser(Role.TRAINER);
        persist(new Trainer(other, "TR" + other.getId(), "Java", month.atDay(1)));
        authenticate(other);
        assertTrue(reports.trainerBatches(month).isEmpty());
        assertThrows(ForbiddenException.class, () -> reports.getMonthlyReport(month, batch.getId(), 0, 10));
        assertThrows(ForbiddenException.class, () -> download(month, ReportExportFormat.EXCEL));
    }

    @Test
    void adminRetainsWholeMonth() {
        authenticate(admin);
        var report = reports.getMonthlyReport(month, batch.getId(), 0, 10);
        assertTrue(report.assignmentPeriods().isEmpty());
        assertEquals(2, report.totalLearners());
        assertEquals(1, report.summary().absentDays());
    }

    @Autowired private com.calibo.attendance.report.service.TrainerLearnerReportService details;

    @Test
    void individualReportMatchesMonthlyTotalsAndExcludesGap() {
        var item = details.read(month, batch.getId(), visible.getId());
        var row = reports.getMonthlyReport(month, batch.getId(), 0, 10).learners().content().getFirst();
        assertEquals(row.attendancePercentage(), item.percentage());
        assertEquals(row.workingDays(), item.workingDays());
        assertEquals(item.workingDays(), item.days().size());
        assertEquals(2, item.days().stream().filter(d -> d.status().equals("PRESENT")).count());
        assertTrue(item.days().stream().noneMatch(d -> d.status().equals("ABSENT")));
        assertEquals(2, item.periods().size());
    }

    @Test
    void individualReportDeniesGapOnlyLearnerAndWrongTrainer() {
        assertThrows(ForbiddenException.class, () -> details.read(month, batch.getId(), excluded.getId()));
        assertThrows(ForbiddenException.class, () -> details.export(month, batch.getId(),
                excluded.getId(), ReportExportFormat.CSV));
        assertThrows(ForbiddenException.class, () -> details.read(month.minusMonths(1), batch.getId(), visible.getId()));
        var other = createUser(Role.TRAINER);
        persist(new Trainer(other, "TR" + other.getId(), "Java", month.atDay(1)));
        authenticate(other);
        assertThrows(ForbiddenException.class, () -> details.read(month, batch.getId(), visible.getId()));
        assertThrows(ForbiddenException.class, () -> details.export(month, batch.getId(),
                visible.getId(), ReportExportFormat.EXCEL));
    }

    @Test
    void individualReportClipsLeaveAndOmitsPrivateInformation() throws Exception {
        persist(new com.calibo.attendance.leave.entity.LeaveApplication(visible,
                com.calibo.attendance.common.enums.LeaveType.FULL_DAY, first.minusDays(1),
                last.plusDays(1), "Confidential reason", null));
        var item = details.read(month, batch.getId(), visible.getId());
        assertEquals(item.periods(), item.history().stream().map(entry -> entry.period()).toList());
        var csv = new String(details.export(month, batch.getId(), visible.getId(),
                ReportExportFormat.CSV), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(csv.contains(visible.getLearnerCode()));
        assertTrue(csv.contains("PENDING"));
        assertFalse(csv.contains("Confidential reason"));
        assertFalse(csv.contains(first.minusDays(1).toString()));
        assertFalse(csv.contains(last.plusDays(1).toString()));
        try (var book = new org.apache.poi.xssf.usermodel.XSSFWorkbook(new java.io.ByteArrayInputStream(
                details.export(month, batch.getId(), visible.getId(), ReportExportFormat.EXCEL)))) {
            var sheet = book.getSheetAt(0);
            assertEquals(1 + item.periods().size() + item.days().size() + item.history().size(),
                    sheet.getLastRowNum());
            assertEquals("Leave", sheet.getRow(sheet.getLastRowNum()).getCell(5).getStringCellValue());
        }
    }

    @Autowired private com.calibo.attendance.settings.service.SystemSettingsService settingService;
    @Autowired private com.calibo.attendance.attendance.service.AttendanceSummaryService attendanceSummaries;

    @Test
    void savedPolicyRecalculatesLearnerTrainerAdminAndExportWithoutEditingMarks() throws Exception {
        var mark = entityManager.createQuery("""
                select a from Attendance a
                where a.learner.id = :id and a.attendanceDate = :day
                """, Attendance.class).setParameter("id", visible.getId())
                .setParameter("day", first).getSingleResult();
        mark.markAttendance(AttendanceStatus.LATE, admin, null);
        entityManager.flush();

        assertEquals(new java.math.BigDecimal("100.00"), details.read(month, batch.getId(), visible.getId()).percentage());
        var policy = java.util.Map.<String, Object>of("lateCreditPercent", 50,
                "countAbsence", true, "approvedLeaveTreatment", "EXCLUDED");
        var key = com.calibo.attendance.settings.service.SystemSettingsReader.ATTENDANCE_CALCULATION_POLICY;
        var change = new com.calibo.attendance.settings.dto.UpdateSystemSettingRequest(policy);
        assertThrows(ForbiddenException.class, () -> settingService.updateSetting(key, change));
        authenticate(visible.getUser());
        assertThrows(ForbiddenException.class, () -> settingService.updateSetting(key, change));
        authenticate(admin);
        var current = settingService.getApplicationSettings();
        var request = new com.calibo.attendance.settings.dto.UpdateApplicationSettingsRequest(
                current.timezone(), current.attendanceCorrectionWindowDays(), current.allowMultipleTrainers(),
                current.defaultWorkingDays(), current.allowPastDateLeaveApplication(),
                current.trainerApprovalEnabled(), current.notificationsEnabled(), current.attendanceWarningTarget(), policy);
        var saved = settingService.updateApplicationSettings(request);
        assertEquals(50, saved.attendanceCalculationPolicy().lateCreditPercent());
        entityManager.flush();
        entityManager.clear();
        assertEquals(50, settings.getAttendanceCalculationPolicy().lateCreditPercent());
        var adminSummary = attendanceSummaries.getLearnerSummary(visible.getId(), month.atDay(1), month.atEndOfMonth());
        assertEquals(new java.math.BigDecimal("50.00"), adminSummary.attendancePercentage());
        assertEquals(1, adminSummary.lateDays());
        assertEquals(1, adminSummary.absentDays());

        authenticate(visible.getUser());
        assertEquals(adminSummary.attendancePercentage(),
                attendanceSummaries.getOwnSummary(month.atDay(1), month.atEndOfMonth()).attendancePercentage());

        authenticate(trainer.getUser());
        var report = reports.getMonthlyReport(month, batch.getId(), 0, 10);
        var row = report.learners().content().getFirst();
        assertEquals(new java.math.BigDecimal("75.00"), row.attendancePercentage());
        assertEquals(row.attendancePercentage(), details.read(month, batch.getId(), visible.getId()).percentage());
        var csv = new String(download(month, ReportExportFormat.CSV), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(csv.contains("75.00") || csv.contains("75.0") || csv.contains(",75,"));
        // Entire test rolls back, including the academy-wide policy change.
    }
}
