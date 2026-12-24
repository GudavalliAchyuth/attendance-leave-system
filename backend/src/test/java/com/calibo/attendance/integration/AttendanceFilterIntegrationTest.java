package com.calibo.attendance.integration;

import com.calibo.attendance.assignment.service.BulkAssignmentService;
import com.calibo.attendance.assignment.service.BulkAssignmentService.*;
import com.calibo.attendance.attendance.service.AttendanceService;
import com.calibo.attendance.attendance.entity.Attendance;
import com.calibo.attendance.common.enums.AttendanceStatus;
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
class AttendanceFilterIntegrationTest {
    @Autowired EntityManager em;
    @Autowired JwtService jwt;
    @Autowired JwtDecoder decoder;
    @Autowired CustomJwtAuthenticationConverter converter;
    @Autowired PasswordService passwords;
    @Autowired SystemSettingsReader settings;
    @Autowired BulkAssignmentService service;
    @Autowired AttendanceService history;
    @Autowired com.calibo.attendance.attendance.service.AttendanceSummaryService summaries;

    @AfterEach void clear() { SecurityContextHolder.clearContext(); }

    @Test void filterBeforePagingAndRespectLearnerAndBatchScope() {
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
            var user = new User(id, id + "@example.com", hash, "Test Learner " + suffix, null, Role.LEARNER);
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
        var preview = service.previewImport(new ImportRequest(rows, day, end));
        var resolved = preview.rows().stream().map(CheckedRow::mapping).toList();
        assertEquals(2, service.confirmImport(new ImportRequest(resolved, day, end)).created());
        em.flush();
        var first = resolved.getFirst();
        var last = resolved.getLast();
        var absent = AttendanceStatus.ABSENT;
        var present = AttendanceStatus.PRESENT;
        for (var row : resolved) {
            var mark = new Attendance(em.find(Learner.class, row.learnerId()),
                    em.find(Batch.class, row.batchId()), day);
            mark.markAttendance(row.equals(first) ? absent : present, admin, null);
            em.persist(mark);
        }
        em.flush();
        String name = "test learner " + suffix;
        String code = first.learnerCode().toLowerCase(Locale.ROOT);
        var page = history.getAcademyHistory(day, day, null, name, 1, 1);
        assertEquals(2, page.getTotalElements());
        assertEquals(1, page.getNumberOfElements());
        assertEquals(1, history.getAcademyHistory(day, day, absent, code, 0, 10).getTotalElements());
        assertTrue(history.getAcademyHistory(day, day, present, code, 0, 10).isEmpty());
        assertTrue(history.getAcademyHistory(day.minusDays(1), day.minusDays(1), null, code, 0, 10).isEmpty());
        assertTrue(history.getBatchHistory(last.batchId(), day, day, null, code, 0, 10).isEmpty());
        assertEquals(1, history.getBatchHistory(first.batchId(), day, day, absent, code, 0, 10).getTotalElements());
        assertTrue(history.getLearnerHistory(first.learnerId(), day, day, present, 0, 10).isEmpty());

        var owner = em.find(Learner.class, first.learnerId()).getUser();
        var access = jwt.generateAccessToken(new CustomUserDetails(owner));
        SecurityContextHolder.getContext().setAuthentication(converter.convert(decoder.decode(access)));
        assertEquals(1, history.getOwnHistory(day, day, absent, 0, 10).getTotalElements());
        assertTrue(history.getOwnHistory(day, day, present, 0, 10).isEmpty());
    }
    @Test void trainerHistoryScopesPartialPeriodsAndGapsBeforePaging() {
        var day = settings.today();
        var start = day.minusDays(6);
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String hash = passwords.encode("TestingOnly!1234");
        var admin = new User("a" + suffix, "a" + suffix + "@example.com", hash, "Admin", null, Role.ADMIN);
        var user = new User("t" + suffix, "t" + suffix + "@example.com", hash, "Trainer", null, Role.TRAINER);
        var learnerUser = new User("l" + suffix, "l" + suffix + "@example.com", hash, "Learner", null, Role.LEARNER);
        em.persist(admin); em.persist(user); em.persist(learnerUser);
        var trainer = new com.calibo.attendance.trainer.entity.Trainer(user, "T" + suffix, "Demo", start);
        var learner = new Learner(learnerUser, "L" + suffix, "Demo", start);
        var batch = new Batch("B" + suffix, "History test", "Demo", start, day.plusDays(1),
                new Short[]{1,2,3,4,5,6,7}, admin);
        em.persist(trainer); em.persist(learner); em.persist(batch); em.flush();
        em.persist(new com.calibo.attendance.assignment.entity.LearnerBatch(learner, batch, start, day, admin));
        em.persist(new com.calibo.attendance.assignment.entity.TrainerBatch(trainer, batch, start.plusDays(1), start.plusDays(1), admin));
        em.persist(new com.calibo.attendance.assignment.entity.TrainerBatch(trainer, batch, day, day, admin));
        for (var date : List.of(start, start.plusDays(1), start.plusDays(3), day)) {
            var mark = new Attendance(learner, batch, date);
            mark.markAttendance(AttendanceStatus.PRESENT, admin, null);
            em.persist(mark);
        }
        em.flush();
        var token = jwt.generateAccessToken(new CustomUserDetails(user));
        SecurityContextHolder.getContext().setAuthentication(converter.convert(decoder.decode(token)));
        var page = history.getBatchHistory(batch.getId(), start, day, AttendanceStatus.PRESENT, learner.getLearnerCode(), 0, 1);
        assertEquals(2, page.getTotalElements());
        assertEquals(day, page.getContent().getFirst().attendanceDate());
        assertEquals(start.plusDays(1), history.getBatchHistory(batch.getId(), start, day, null, 1, 1).getContent().getFirst().attendanceDate());
        assertTrue(history.getBatchHistory(batch.getId(), start, day, null, "not-a-learner", 0, 10).isEmpty());
        assertEquals(2, summaries.getBatchSummary(batch.getId(), start, day).presentDays());
        assertThrows(com.calibo.attendance.common.exception.ForbiddenException.class,
                () -> history.getBatchHistory(batch.getId(), start.plusDays(3), start.plusDays(3), null, 0, 10));
        assertThrows(com.calibo.attendance.common.exception.ForbiddenException.class,
                () -> summaries.getBatchSummary(batch.getId(), start.plusDays(3), start.plusDays(3)));
    }

}
