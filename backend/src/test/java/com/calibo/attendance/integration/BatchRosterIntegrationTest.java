package com.calibo.attendance.integration;

import com.calibo.attendance.auth.security.CustomUserDetails;
import com.calibo.attendance.auth.service.JwtService;
import com.calibo.attendance.auth.security.CustomJwtAuthenticationConverter;

import com.calibo.attendance.assignment.service.AssignmentService;
import com.calibo.attendance.assignment.service.BulkAssignmentService;
import com.calibo.attendance.assignment.service.BulkAssignmentService.BatchRoster;
import com.calibo.attendance.common.exception.ConflictException;
import java.util.List;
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

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK
)
@ActiveProfiles("test")
@Transactional
class BatchRosterIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired private BulkAssignmentService bulk;
    @Autowired private AssignmentService assignments;
    @Autowired private SystemSettingsReader settings;
    @Autowired private JwtService jwtService;
    @Autowired private JwtDecoder jwtDecoder;
    @Autowired private CustomJwtAuthenticationConverter jwtConverter;
    private Batch batch;
    private Learner learner;
    private Trainer trainer;
    private User admin;
    private LocalDate day;
    private BatchRoster request;

    @BeforeEach
    void setup() {
        SecurityContextHolder.clearContext();
        assertEquals("attendance_test_db", entityManager.createNativeQuery(
                "SELECT current_database()").getSingleResult());
        admin = createUser(Role.ADMIN);
        learner = createLearner(createUser(Role.LEARNER));
        day = settings.today();
        var instructor = createUser(Role.TRAINER);
        trainer = persist(new Trainer(instructor, "TR" + instructor.getId(), "Java", day));
        batch = persist(new Batch("QA" + admin.getId(), "Roster test", "Java", day,
                day.plusMonths(1), new Short[]{1,2,3,4,5}, admin));
        request = new BatchRoster(batch.getId(), List.of(learner.getId()), List.of(trainer.getId()),
                day, day.plusDays(1));
        authenticate(admin);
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
                "Roster Test User",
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
    void previewsWithoutSavingAndConfirmsBothRoles() {
        var result = bulk.previewRoster(request);
        assertEquals(2, result.eligible());
        assertEquals(0, result.created());
        assertTrue(assignments.getBatchRoster(batch.getId(), day).isEmpty());
        assertTrue(assignments.getBatchTrainers(batch.getId(), day).isEmpty());
        assertEquals(2, bulk.assignRoster(request).created());
        assertEquals(1, assignments.getBatchRoster(batch.getId(), day).size());
        assertEquals(1, assignments.getBatchTrainers(batch.getId(), day).size());
        assertEquals(2, bulk.previewRoster(request).issues().size());
    }

    @Test
    void learnerConflictDoesNotHideEligibleTrainer() {
        persist(new LearnerBatch(learner, batch, day.plusDays(1), day.plusDays(2), admin));
        var result = bulk.previewRoster(request);
        assertEquals(1, result.eligible());
        assertEquals(learner.getId(), result.issues().getFirst().learnerId());
        assertTrue(assignments.getBatchTrainers(batch.getId(), day).isEmpty());
    }

    @Test
    void staleTrainerConflictMarksWholeTransactionForRollback() {
        assertEquals(2, bulk.previewRoster(request).eligible());
        persist(new TrainerBatch(trainer, batch, day, day.plusDays(1), admin));
        var tx = new org.springframework.transaction.support.TransactionTemplate(transactionManager);
        tx.executeWithoutResult(status -> {
            assertFalse(status.isRollbackOnly());
            assertThrows(ConflictException.class, () -> bulk.assignRoster(request));
            assertTrue(status.isRollbackOnly());
            status.setRollbackOnly();
        });
    }

    @Autowired private org.springframework.transaction.PlatformTransactionManager transactionManager;

    @Test
    void trainerCannotAssignRoster() {
        authenticate(trainer.getUser());
        assertThrows(ForbiddenException.class, () -> bulk.assignRoster(request));
    }
}
