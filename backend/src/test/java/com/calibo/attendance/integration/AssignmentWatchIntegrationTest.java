package com.calibo.attendance.integration;

import com.calibo.attendance.assignment.service.BulkAssignmentService;
import com.calibo.attendance.assignment.service.BulkAssignmentService.*;
import com.calibo.attendance.attendance.service.AttendanceWatch;
import com.calibo.attendance.auth.security.CustomJwtAuthenticationConverter;
import com.calibo.attendance.auth.security.CustomUserDetails;
import com.calibo.attendance.auth.service.JwtService;
import com.calibo.attendance.auth.service.PasswordService;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.settings.service.SystemSettingsReader;
import com.calibo.attendance.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AssignmentWatchIntegrationTest {
    @Autowired EntityManager em;
    @Autowired JwtService jwt;
    @Autowired JwtDecoder decoder;
    @Autowired CustomJwtAuthenticationConverter converter;
    @Autowired PasswordService passwords;
    @Autowired SystemSettingsReader settings;
    @Autowired BulkAssignmentService service;
    @Autowired AttendanceWatch watch;
    @Autowired org.springframework.jdbc.core.JdbcTemplate db;
    @Autowired com.calibo.attendance.attendance.service.AttendanceSummaryService summaries;
    @Autowired com.calibo.attendance.auth.authorization.service.AuthorizationService auth;
    @Autowired com.calibo.attendance.notification.service.NotificationService notifications;

    @Autowired com.calibo.attendance.auth.service.AlertMail alerts;

    @AfterEach void clear() { SecurityContextHolder.clearContext(); }

    @Test void previewAndConfirmAcrossBatches() {
        assertEquals("attendance_test_db", em.createNativeQuery("select current_database()").getSingleResult());
        var day = settings.today();
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String hash = passwords.encode("TestingOnly!1234");
        var admin = new User("admin" + suffix, "admin" + suffix + "@example.com",
                hash, "Test Admin", null, Role.ADMIN);
        em.persist(admin);
        em.flush();
        var token = jwt.generateAccessToken(new CustomUserDetails(admin));
        SecurityContextHolder.getContext().setAuthentication(converter.convert(decoder.decode(token)));
        List<Mapping> rows = new ArrayList<>();
        for (String key : List.of("a", "b")) {
            String id = key + suffix;
            var user = new User(id, id + "@example.com", hash, "Test Learner", null, Role.LEARNER);
            em.persist(user);
            var learner = new Learner(user, "L" + id.toUpperCase(Locale.ROOT), "Demo", day);
            var batch = new Batch("B" + id.toUpperCase(Locale.ROOT), "Test " + key, "Testing", day,
                    day.plusDays(30), new Short[]{1,2,3,4,5,6,7}, admin);
            em.persist(learner);
            em.persist(batch);
            rows.add(new Mapping(learner.getLearnerCode(), batch.getBatchCode(), null, null));
        }
        em.flush();
        var end = day.plusDays(7);
        var duplicates = service.previewImport(new ImportRequest(
                List.of(rows.getFirst(), rows.getFirst()), day, end));
        assertTrue(duplicates.rows().stream().allMatch(r -> r.error() != null));
        var request = new ImportRequest(rows, day, end);
        var report = service.previewImport(request);
        assertTrue(report.rows().stream().allMatch(r -> r.error() == null));
        var resolved = report.rows().stream().map(CheckedRow::mapping).toList();
        assertEquals(2, service.confirmImport(new ImportRequest(resolved, day, end)).created());
        em.flush();
        assertTrue(service.previewImport(request).rows().stream().allMatch(r -> r.error() != null));
        assertTrue(watch.warnings().stream().noneMatch(w ->
                rows.stream().anyMatch(row -> row.learnerCode().equals(w.code()))));

        var first = resolved.getFirst();
        var learner = em.find(Learner.class, first.learnerId());
        var mark = new com.calibo.attendance.attendance.entity.Attendance(
                learner, em.find(Batch.class, first.batchId()), day);
        mark.markAttendance(com.calibo.attendance.common.enums.AttendanceStatus.ABSENT, admin, null);
        em.persist(mark);
        var trainer = new User("trainer" + suffix, "trainer" + suffix + "@example.com", hash,
                "Test Trainer", null, Role.TRAINER);
        em.persist(trainer);
        em.flush();
        db.update("insert into trainers(user_id, trainer_code) values (?, ?)",
                trainer.getId(), "T" + suffix);
        db.update("""
                insert into trainer_batches(trainer_id, batch_id, assigned_from, assigned_to, assigned_by)
                select id, ?, ?, ?, ? from trainers where user_id = ?
                """, resolved.getLast().batchId(), day, end, admin.getId(), trainer.getId());
        assertTrue(watch.warnings().stream().anyMatch(w ->
                first.learnerCode().equals(w.code()) && w.risk().level().equals("LOW")));
        var zone = settings.getTimezone();
        var evening = java.time.Clock.fixed(day.atTime(17, 0).atZone(zone).toInstant(), zone);
        var daily = org.mockito.Mockito.mock(com.calibo.attendance.auth.service.AlertMail.class);
        org.mockito.Mockito.when(daily.dailyEnabled()).thenReturn(true);
        var early = java.time.Clock.offset(evening, java.time.Duration.ofMinutes(-1));
        new AttendanceWatch(db, em, summaries, auth, settings, notifications, early, daily).remind();
        org.mockito.Mockito.verify(daily, org.mockito.Mockito.never()).daily(
                org.mockito.Mockito.anyLong(), org.mockito.Mockito.any(), org.mockito.Mockito.anyString());
        var job = new AttendanceWatch(db, em, summaries, auth, settings, notifications, evening, daily);
        job.remind();
        org.mockito.Mockito.verify(daily).daily(org.mockito.Mockito.eq(learner.getUser().getId()),
                org.mockito.Mockito.eq(day), org.mockito.Mockito.argThat(s -> s.contains("Absent") && s.contains("0.00%")));
        org.mockito.Mockito.verify(daily).daily(org.mockito.Mockito.eq(em.find(Learner.class,
                resolved.getLast().learnerId()).getUser().getId()), org.mockito.Mockito.eq(day),
                org.mockito.Mockito.argThat(s -> s.contains("Pending") && s.contains("Not available")));
        org.mockito.Mockito.clearInvocations(daily);
        db.update("insert into holidays(holiday_name, holiday_date, batch_id, created_by) values (?,?,?,?)",
                "Day off", day, first.batchId(), admin.getId());
        db.update("update batches set working_days=array[?]::smallint[] where id=?",
                day.plusDays(1).getDayOfWeek().getValue(), resolved.getLast().batchId());
        em.clear();
        job.remind();
        em.flush();
        job.remind();
        em.flush();
        org.mockito.Mockito.verify(daily, org.mockito.Mockito.never()).daily(
                org.mockito.Mockito.anyLong(), org.mockito.Mockito.any(), org.mockito.Mockito.anyString());
        for (Long recipient : List.of(trainer.getId(), learner.getUser().getId())) {
            assertEquals(1, db.queryForObject(
                    "select count(*) from notifications where user_id = ? and type = 'ATTENDANCE'",
                    Integer.class, recipient).intValue());
        }
    }
}
