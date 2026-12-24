package com.calibo.attendance.integration;

import com.calibo.attendance.assignment.dto.EndAssignmentRequest;
import com.calibo.attendance.assignment.entity.LearnerBatch;
import com.calibo.attendance.assignment.entity.TrainerBatch;
import com.calibo.attendance.assignment.service.AssignmentService;
import com.calibo.attendance.auth.security.CustomJwtAuthenticationConverter;
import com.calibo.attendance.auth.security.CustomUserDetails;
import com.calibo.attendance.auth.service.JwtService;
import com.calibo.attendance.auth.service.PasswordService;
import com.calibo.attendance.batch.dto.UpdateBatchRequest;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.batch.service.BatchService;
import com.calibo.attendance.common.enums.*;
import com.calibo.attendance.common.exception.*;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.trainer.entity.Trainer;
import com.calibo.attendance.settings.service.SystemSettingsReader;
import com.calibo.attendance.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BatchScheduleIntegrationTest {
    @Autowired EntityManager em;
    @Autowired JdbcTemplate db;
    @Autowired JwtService jwt;
    @Autowired JwtDecoder decoder;
    @Autowired CustomJwtAuthenticationConverter converter;
    @Autowired PasswordService passwords;
    @Autowired SystemSettingsReader settings;
    @Autowired BatchService batches;
    @Autowired AssignmentService assignments;
    private LocalDate day;
    private User admin;
    private Batch batch;
    private LearnerBatch learnerAssignment;
    private TrainerBatch trainerAssignment;

    private <T> T persist(T value) { em.persist(value); em.flush(); return value; }
    private User user(Role role) {
        String id = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        return persist(new User("test" + id, id + "@example.test",
                passwords.encode("TestingOnly!1234"), "Schedule Test", null, role));
    }
    private void login(User user) {
        var token = jwt.generateAccessToken(new CustomUserDetails(user));
        SecurityContextHolder.getContext().setAuthentication(converter.convert(decoder.decode(token)));
    }
    @BeforeEach void setup() {
        assertEquals("attendance_test_db", db.queryForObject("select current_database()", String.class));
        day = settings.today();
        admin = user(Role.ADMIN);
        login(admin);
        batch = persist(new Batch("B" + UUID.randomUUID(), "Schedule Test", "Testing", day,
                day.plusDays(30), new Short[]{1,2,3,4,5,6,7}, admin));
        User lu = user(Role.LEARNER);
        var learner = persist(new Learner(lu, "L" + lu.getId(), "Test", day));
        User tu = user(Role.TRAINER);
        var trainer = persist(new Trainer(tu, "T" + tu.getId(), "Testing", day));
        learnerAssignment = persist(new LearnerBatch(learner, batch, day, day.plusDays(10), admin));
        trainerAssignment = persist(new TrainerBatch(trainer, batch, day, day.plusDays(10), admin));
    }
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }
    private UpdateBatchRequest request(LocalDate start, LocalDate end) {
        return new UpdateBatchRequest(batch.getBatchCode(), batch.getBatchName(), batch.getCourseName(),
                start, end, List.of(1,2,3,4,5,6,7));
    }
    @Test void extendsBatchWithoutChangingAssignments() {
        batches.updateBatch(batch.getId(), request(day, day.plusDays(40)));
        em.flush(); em.refresh(batch); em.refresh(learnerAssignment); em.refresh(trainerAssignment);
        assertEquals(day.plusDays(40), em.find(Batch.class, batch.getId()).getEndDate());
        assertEquals(day.plusDays(10), em.find(LearnerBatch.class, learnerAssignment.getId()).getAssignedTo());
        assertEquals(day.plusDays(10), em.find(TrainerBatch.class, trainerAssignment.getId()).getAssignedTo());
        assertEquals(1, db.queryForObject("select count(*) from activity_logs where entity_id = ? and title = 'Batch end date changed'", Integer.class, batch.getId()));
        if (settings.isNotificationsEnabled()) {
            for (Long id : List.of(learnerAssignment.getLearner().getUser().getId(), trainerAssignment.getTrainer().getUser().getId())) {
                assertEquals(1, db.queryForObject("select count(*) from notifications where user_id = ? and title = 'Batch schedule updated'", Integer.class, id));
            }
        }
    }
    @Test void shortensBatchWithinAssignmentBounds() {
        batches.updateBatch(batch.getId(), request(day, day.plusDays(15)));
        em.flush(); em.refresh(batch);
        assertEquals(day.plusDays(15), batch.getEndDate());
    }
    @Test void rejectsShorteningAcrossAssignments() {
        assertThrows(BusinessRuleException.class, () -> batches.updateBatch(batch.getId(), request(day, day.plusDays(5))));
        assertEquals(day.plusDays(30), batch.getEndDate());
    }
    @Test void rejectsChangingAssignedBatchStart() {
        assertThrows(BusinessRuleException.class, () -> batches.updateBatch(batch.getId(), request(day.minusDays(1), day.plusDays(30))));
    }
    @Test void extendsLearnerAssignment() {
        assignments.extendLearnerAssignment(learnerAssignment.getId(), new EndAssignmentRequest(day.plusDays(20)));
        em.flush(); em.refresh(learnerAssignment);
        assertEquals(day.plusDays(20), learnerAssignment.getAssignedTo());
        assertEquals(day, learnerAssignment.getAssignedFrom());
    }
    @Test void extendsTrainerAssignment() {
        assignments.extendTrainerAssignment(trainerAssignment.getId(), new EndAssignmentRequest(day.plusDays(20)));
        em.flush(); em.refresh(trainerAssignment);
        assertEquals(day.plusDays(20), trainerAssignment.getAssignedTo());
        assertEquals(day, trainerAssignment.getAssignedFrom());
    }
    @Test void rejectsExtensionBeyondBatch() {
        assertThrows(BusinessRuleException.class, () -> assignments.extendLearnerAssignment(learnerAssignment.getId(), new EndAssignmentRequest(day.plusDays(31))));
    }
    @Test void rejectsNonIncreasingAssignmentEnd() {
        assertThrows(BusinessRuleException.class, () -> assignments.extendTrainerAssignment(trainerAssignment.getId(), new EndAssignmentRequest(day.plusDays(10))));
    }
    @Test void rejectsTrainerBatchEdit() {
        login(trainerAssignment.getTrainer().getUser());
        assertThrows(ForbiddenException.class, () -> batches.updateBatch(batch.getId(), request(day, day.plusDays(40))));
    }
    @Test void rejectsLearnerAssignmentExtension() {
        login(learnerAssignment.getLearner().getUser());
        assertThrows(ForbiddenException.class, () -> assignments.extendLearnerAssignment(learnerAssignment.getId(), new EndAssignmentRequest(day.plusDays(20))));
    }
}
