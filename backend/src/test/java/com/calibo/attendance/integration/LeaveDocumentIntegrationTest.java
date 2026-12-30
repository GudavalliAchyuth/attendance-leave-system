package com.calibo.attendance.integration;

import com.calibo.attendance.auth.security.CustomUserDetails;
import com.calibo.attendance.auth.service.JwtService;
import com.calibo.attendance.auth.security.CustomJwtAuthenticationConverter;

import com.calibo.attendance.assignment.service.AssignmentService;
import com.calibo.attendance.report.dto.*;
import com.calibo.attendance.report.service.IndividualReportService;
import com.calibo.attendance.report.service.ReportExportService;
import com.calibo.attendance.leave.entity.LeaveApplication;
import com.calibo.attendance.assignment.entity.LearnerBatch;
import com.calibo.attendance.assignment.entity.TrainerBatch;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.trainer.entity.Trainer;
import com.calibo.attendance.leave.service.LeaveService;
import com.calibo.attendance.leave.dto.CreateLeaveRequest;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.settings.service.SystemSettingsReader;
import org.springframework.mock.web.MockMultipartFile;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.enums.LeaveType;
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

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK
)
@ActiveProfiles("test")
@Transactional
class LeaveDocumentIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private LeaveService leaves;
    @Autowired private AssignmentService assignments;
    @Autowired private SystemSettingsReader settings;
    @Autowired private com.calibo.attendance.attendance.service.WorkingDayService workingDays;
    private User admin;
    private User instructor;
    private Batch batch;
    private Learner learner;
    private LocalDate day;
    private Long leaveId;
    private final byte[] png = java.util.Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=");

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private CustomJwtAuthenticationConverter jwtConverter;

    private User firstUser;
    private User secondUser;

    @BeforeEach
    void setUp() {

        SecurityContextHolder.clearContext();

        String databaseName = (String) entityManager
                .createNativeQuery(
                        "SELECT current_database()"
                )
                .getSingleResult();

        assertEquals(
                "attendance_test_db",
                databaseName
        );

        firstUser = createUser(Role.LEARNER);
        secondUser = createUser(Role.LEARNER);

        admin = createUser(Role.ADMIN);
        instructor = createUser(Role.TRAINER);
        day = settings.today().plusDays(1).with(java.time.temporal.TemporalAdjusters
                .nextOrSame(java.time.DayOfWeek.MONDAY));
        LocalDate start = settings.today().minusDays(10);
        LocalDate end = day.plusMonths(1);
        learner = createLearner(firstUser);
        createLearner(secondUser);
        var trainer = persist(new Trainer(instructor, "TR" + instructor.getId(), "Java", start));
        batch = persist(new Batch("QA" + admin.getId(), "Document tests", "Java", start,
                end, new Short[]{1,2,3,4,5}, admin));
        while (day.isBefore(end) && !workingDays.isWorkingDay(batch, day)) day = day.plusDays(1);
        persist(new LearnerBatch(learner, batch, start, end, admin));
        persist(new TrainerBatch(trainer, batch, start, end, admin));
        authenticate(firstUser);
        var result = leaves.applyWithDocument(request(day),
                new MockMultipartFile("document", "proof.png", "image/png", png));
        assertTrue(result.supportingDocumentAvailable());
        leaveId = result.id();
        entityManager.flush();
        entityManager.clear();
    }

    private CreateLeaveRequest request(LocalDate date) {
        return new CreateLeaveRequest(LeaveType.FULL_DAY, date, date, "Test leave", null);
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
                "Document Test User",
                null,
                role
        ));
    }

    private Learner createLearner(User user) {

        return persist(new Learner(
                user,
                "TEST-LRN-" + user.getId(),
                "Test Institution",
                settings.today().minusMonths(1)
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

    @Test
    void readsStoredBytesForOwnerAdminAndAssignedTrainer() {
        for (var who : java.util.List.of(firstUser, admin, instructor)) {
            authenticate(who);
            assertArrayEquals(png, leaves.readDocument(leaveId).bytes());
        }
    }

    @Test
    void deniesAnotherLearner() {
        authenticate(secondUser);
        assertThrows(ForbiddenException.class, () -> leaves.readDocument(leaveId));
    }

    @Test
    void filtersBeforePaginationAndHandlesBlankDates() {
        authenticate(admin);
        var matches = leaves.getApplications(null, null, null, null, 0, 5,
                batch.getBatchCode(), learner.getLearnerCode());
        assertEquals(leaveId, matches.getContent().getFirst().id());
        assertTrue(leaves.getApplications(day, day, null, learner.getId(), 0, 5,
                "NoSuchBatch", "").isEmpty());
        assertTrue(leaves.getApplications(day.plusDays(1), day.plusDays(2), null,
                learner.getId(), 0, 5, "", "").isEmpty());
    }

    @Test
    void trainerCanSeeCurrentContactAndAllStatuses() {
        authenticate(instructor);
        var rows = assignments.currentTrainerRoster(batch.getId());
        assertEquals(firstUser.getEmail(), rows.getFirst().email());
        assertEquals(leaveId, leaves.getApplications(null, null, null, null,
                0, 10).getContent().getFirst().id());
    }

    @Test
    void unrelatedTrainerCannotSeeContacts() {
        User other = createUser(Role.TRAINER);
        persist(new Trainer(other, "TR" + other.getId(), "Java", settings.today()));
        authenticate(other);
        assertThrows(ForbiddenException.class, () -> assignments.currentTrainerRoster(batch.getId()));
    }

    @Test
    void unrelatedTrainerCannotReadDocument() {
        User other = createUser(Role.TRAINER);
        persist(new Trainer(other, "TR" + other.getId(), "Java", settings.today()));
        authenticate(other);
        assertThrows(ForbiddenException.class, () -> leaves.readDocument(leaveId));
    }

    @Test
    void rejectsWrongContent() {
        authenticate(firstUser);
        assertThrows(BadRequestException.class, () -> leaves.applyWithDocument(request(day.plusDays(1)),
                new MockMultipartFile("document", "fake.pdf", "application/pdf", png)));
    }

    @Test
    void rejectsOversizedUpload() {
        authenticate(firstUser);
        assertThrows(BadRequestException.class, () -> leaves.applyWithDocument(request(day.plusDays(1)),
                new MockMultipartFile("document", "large.png", "image/png", new byte[921601])));
    }

    @Autowired private IndividualReportService reports;
    @Autowired private ReportExportService exports;

    private LeaveApplication historicalApplication() {
        var today = settings.today();
        return persist(new LeaveApplication(entityManager.find(Learner.class, learner.getId()),
                LeaveType.FULL_DAY, today.minusDays(2), today, "Private test reason", null));
    }

    @Test
    void includesOverlappingRequestsAndExcludesFutureLeave() {
        var application = historicalApplication();
        var today = settings.today();
        authenticate(admin);
        var report = reports.getIndividualReport(learner.getId(), today, today, 0, 10);
        assertEquals(1, report.leaveHistory().size());
        assertEquals(application.getId(), report.leaveHistory().getFirst().id());
        assertEquals(today.minusDays(2), report.leaveHistory().getFirst().fromDate());
    }

    @Test
    void ownReportIncludesCancelledApplications() {
        var application = historicalApplication();
        application.cancel();
        entityManager.flush();
        authenticate(firstUser);
        var today = settings.today();
        var report = reports.getOwnReport(today, today, 0, 10);
        assertEquals("CANCELLED", report.leaveHistory().getFirst().status().name());
    }

    @Test
    void noLeaveReturnsEmptyList() {
        authenticate(firstUser);
        var today = settings.today();
        assertTrue(reports.getOwnReport(today, today, 0, 10).leaveHistory().isEmpty());
    }

    @Test
    void cannotReadAnotherLearnersReportHistory() {
        authenticate(secondUser);
        var today = settings.today();
        assertThrows(ForbiddenException.class, () ->
                reports.getIndividualReport(learner.getId(), today, today, 0, 10));
    }

    private byte[] exportHistory(ReportExportFormat format) {
        historicalApplication();
        authenticate(admin);
        LocalDate today = settings.today();
        var filters = new ReportFilterRequest(today, today, null, learner.getId(), null, null);
        return exports.exportReport(new ReportExportRequest(ReportType.INDIVIDUAL,
                format, filters)).content();
    }

    @Test
    void csvIncludesSummaryAndLeaveWithoutPrivateReason() {
        String csv = new String(exportHistory(ReportExportFormat.CSV),
                java.nio.charset.StandardCharsets.UTF_8);
        assertEquals(3L, csv.lines().count());
        assertTrue(csv.contains("Summary"));
        assertTrue(csv.contains("PENDING"));
        assertFalse(csv.contains("Private test reason"));
    }

    @Test
    void excelLeavesTotalsBlankOnLeaveRows() throws java.io.IOException {
        byte[] content = exportHistory(ReportExportFormat.EXCEL);
        try (var book = new org.apache.poi.xssf.usermodel.XSSFWorkbook(
                new java.io.ByteArrayInputStream(content))) {
            var sheet = book.getSheetAt(0);
            assertEquals(2, sheet.getLastRowNum());
            assertEquals("Summary", sheet.getRow(1).getCell(14).getStringCellValue());
            assertEquals("Leave", sheet.getRow(2).getCell(14).getStringCellValue());
            assertEquals(org.apache.poi.ss.usermodel.CellType.BLANK,
                    sheet.getRow(2).getCell(4).getCellType());
            assertEquals("PENDING", sheet.getRow(2).getCell(19).getStringCellValue());
        }
    }

    @Test
    void calendarShowsExistingLeaveAndSkipsDaysOff() {
        var sat = day.with(java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.SATURDAY));
        var calendar = leaves.calendar(day, sat.plusDays(1));
        assertEquals("PENDING", calendar.excluded().get(day));
        assertEquals("DAY_OFF", calendar.excluded().get(sat));
        assertEquals("DAY_OFF", calendar.excluded().get(sat.plusDays(1)));
        assertEquals(settings.today(), leaves.calendar(null, null).today());
    }

    @Test
    void calendarUsesOnlySignedInLearnerMemberships() {
        authenticate(secondUser);
        assertEquals("NO_BATCH", leaves.calendar(day, day).excluded().get(day));
    }

    @Test
    void calendarRejectsOversizedRanges() {
        assertThrows(BadRequestException.class, () -> leaves.calendar(day, day.plusDays(366)));
    }

    @Test
    void calendarMatchesEligibleHalfDaySubmission() {
        var next = day.plusDays(1);
        while (next.isBefore(batch.getEndDate()) && !workingDays.isWorkingDay(batch, next)) {
            next = next.plusDays(1);
        }
        assertEquals(java.util.List.of(next), leaves.calendar(next, next).available());
        var response = leaves.applyLeave(new CreateLeaveRequest(LeaveType.HALF_DAY,
                next, next, "Test half day request", null));
        assertNotNull(response.id());
        assertEquals("PENDING", leaves.calendar(next, next).excluded().get(next));
    }

    @Autowired private com.calibo.attendance.chatbot.service.ChatbotOrchestrationService namedBot;

    @Test void namedLookupRespectsVisibleDuplicates() {
        String question = "Show pending leave documents for Document Test User " + java.time.YearMonth.from(day);
        authenticate(admin);
        var ambiguous = namedBot.processQuestion(question);
        assertEquals("CLARIFICATION_REQUIRED", ambiguous.get("status"));
        assertNull(ambiguous.get("data"));
        authenticate(instructor);
        var answer = namedBot.processQuestion(question);
        assertEquals("GET_LEARNER_DETAILS", answer.get("tool"));
        var data = (java.util.Map<?,?>)answer.get("data");
        var records = (java.util.List<?>)data.get("records");
        assertEquals(1, records.size());
        var record = (java.util.Map<?,?>)records.getFirst();
        assertEquals(leaveId, record.get("applicationId"));
        assertTrue(Boolean.TRUE.equals(record.get("document")));
        assertNull(record.get("reason"));
    }

    @Test void namedLookupDoesNotRevealHiddenLearners() {
        String lookup = "Leave for " + learner.getLearnerCode();
        authenticate(secondUser);
        assertEquals("ACCESS_DENIED", namedBot.processQuestion(lookup).get("status"));
        var other = createUser(Role.TRAINER);
        persist(new Trainer(other, "TR" + other.getId(), "Java", settings.today()));
        authenticate(other);
        var hidden = namedBot.processQuestion(lookup);
        assertEquals("NOT_FOUND", hidden.get("status"));
        assertNull(hidden.get("data"));
        assertEquals(namedBot.processQuestion("Leave for UNKNOWN-999").get("message"), hidden.get("message"));
    }

    @Test void namedCombinedLookupByCode() {
        for (var user : java.util.List.of(admin, instructor)) {
            authenticate(user);
            var answer = namedBot.processQuestion("Attendance and leave for " + learner.getLearnerCode() + " this month");
            assertEquals("SUCCESS", answer.get("status"));
            assertEquals("GET_LEARNER_DETAILS", answer.get("tool"));
            var data = (java.util.Map<?,?>)answer.get("data");
            assertEquals(learner.getLearnerCode(), data.get("learnerCode"));
            assertEquals(java.time.YearMonth.from(settings.today()).toString(), data.get("month"));
            assertTrue(answer.get("message").toString().contains(batch.getBatchCode()));
            assertTrue(answer.get("message").toString().contains("Leave applications"));
        }
    }

    @Test void namedReasonsAndMonthValidation() {
        authenticate(admin);
        String question = "Leave reasons for " + learner.getLearnerCode() + " ";
        assertEquals("INVALID_REQUEST", namedBot.processQuestion(question + "2026-13").get("status"));
        var answer = namedBot.processQuestion(question + java.time.YearMonth.from(day));
        assertEquals("SUCCESS", answer.get("status"));
        assertTrue(answer.get("message").toString().contains("Test leave"));
    }
}
