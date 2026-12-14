package com.calibo.attendance.integration;

import com.calibo.attendance.assignment.entity.LearnerBatch;
import com.calibo.attendance.assignment.entity.TrainerBatch;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.enums.LeaveType;
import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.common.enums.LeaveDecision;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.trainer.entity.Trainer;
import com.calibo.attendance.leave.entity.LeaveApplication;
import com.calibo.attendance.leave.entity.LeaveApproval;
import com.calibo.attendance.user.entity.User;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@ActiveProfiles("test")
@Transactional
class AssignmentLeaveIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    private static final LocalDate START_DATE =
            LocalDate.of(2026, 12, 1);

    private static final LocalDate END_DATE =
            LocalDate.of(2027, 3, 31);

    private static final LocalDate LEAVE_DATE =
            LocalDate.of(2026, 12, 21);

    @BeforeEach
    void verifyTestDatabase() {

        String databaseName = (String) entityManager
                .createNativeQuery(
                        "SELECT current_database()"
                )
                .getSingleResult();

        assertEquals(
                "attendance_test_db",
                databaseName
        );
    }

    // Reusable persistence method

    private <T> T persist(T entity) {

        entityManager.persist(entity);
        entityManager.flush();

        return entity;
    }

    // Create test user

    private User createUser(Role role) {

        String suffix = UUID.randomUUID()
                .toString()
                .replace("-", "");

        return persist(new User(
                "test_" + suffix,
                suffix + "@example.test",
                "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                "Integration Test User",
                null,
                role
        ));
    }

    // Create test learner

    private Learner createLearner() {

        User user = createUser(Role.LEARNER);

        return persist(new Learner(
                user,
                "TEST-LRN-" + user.getId(),
                "Test Institution",
                START_DATE
        ));
    }

    // Create test trainer

    private Trainer createTrainer() {

        User user = createUser(Role.TRAINER);

        return persist(new Trainer(
                user,
                "TEST-TRN-" + user.getId(),
                "Java Full Stack",
                START_DATE
        ));
    }

    // Create test batch

    private Batch createBatch(User admin) {

        String suffix = UUID.randomUUID()
                .toString();

        return persist(new Batch(
                "TEST-" + suffix,
                "Integration Test Batch",
                "Java Full Stack",
                START_DATE,
                END_DATE,
                new Short[]{1, 2, 3, 4, 5},
                admin
        ));
    }

    // Create test leave application

    private LeaveApplication createLeave(
            Learner learner,
            LeaveType leaveType
    ) {

        LocalDate toDate =
                leaveType == LeaveType.HALF_DAY
                        ? LEAVE_DATE
                        : LEAVE_DATE.plusDays(2);

        return persist(new LeaveApplication(
                learner,
                leaveType,
                LEAVE_DATE,
                toDate,
                "Integration test leave reason",
                null
        ));
    }

    // IT07 - Learner assignment persistence

    @Test
    void shouldPersistLearnerBatchAssignment() {

        User admin = createUser(Role.ADMIN);
        Learner learner = createLearner();
        Batch batch = createBatch(admin);

        LearnerBatch assignment = persist(
                new LearnerBatch(
                        learner,
                        batch,
                        START_DATE,
                        null,
                        admin
                )
        );

        Long assignmentId = assignment.getId();

        entityManager.clear();

        LearnerBatch saved = entityManager.find(
                LearnerBatch.class,
                assignmentId
        );

        assertNotNull(saved);

        assertEquals(
                learner.getId(),
                saved.getLearner().getId()
        );

        assertEquals(
                batch.getId(),
                saved.getBatch().getId()
        );

        assertEquals(
                admin.getId(),
                saved.getAssignedBy().getId()
        );

        assertEquals(
                START_DATE,
                saved.getAssignedFrom()
        );

        assertNull(saved.getAssignedTo());
        assertTrue(saved.isOpenEnded());
        assertTrue(saved.isAssignedOn(START_DATE));
        assertNotNull(saved.getCreatedAt());
    }

    // IT08 - Close learner assignment

    @Test
    void shouldCloseLearnerBatchAssignment() {

        User admin = createUser(Role.ADMIN);
        Learner learner = createLearner();
        Batch batch = createBatch(admin);

        LearnerBatch assignment = persist(
                new LearnerBatch(
                        learner,
                        batch,
                        START_DATE,
                        null,
                        admin
                )
        );

        Long assignmentId = assignment.getId();

        LocalDate closingDate =
                START_DATE.plusDays(10);

        assignment.setAssignedTo(closingDate);

        entityManager.flush();
        entityManager.clear();

        LearnerBatch saved = entityManager.find(
                LearnerBatch.class,
                assignmentId
        );

        assertEquals(
                closingDate,
                saved.getAssignedTo()
        );

        assertFalse(saved.isOpenEnded());

        assertTrue(
                saved.isAssignedOn(closingDate)
        );

        assertFalse(
                saved.isAssignedOn(
                        closingDate.plusDays(1)
                )
        );
    }

    // IT09 - Trainer assignment persistence

    @Test
    void shouldPersistTrainerBatchAssignment() {

        User admin = createUser(Role.ADMIN);
        Trainer trainer = createTrainer();
        Batch batch = createBatch(admin);

        TrainerBatch assignment = persist(
                new TrainerBatch(
                        trainer,
                        batch,
                        START_DATE,
                        END_DATE,
                        admin
                )
        );

        Long assignmentId = assignment.getId();

        entityManager.clear();

        TrainerBatch saved = entityManager.find(
                TrainerBatch.class,
                assignmentId
        );

        assertNotNull(saved);

        assertEquals(
                trainer.getId(),
                saved.getTrainer().getId()
        );

        assertEquals(
                batch.getId(),
                saved.getBatch().getId()
        );

        assertEquals(
                admin.getId(),
                saved.getAssignedBy().getId()
        );

        assertEquals(
                START_DATE,
                saved.getAssignedFrom()
        );

        assertEquals(
                END_DATE,
                saved.getAssignedTo()
        );

        assertTrue(
                saved.isAssignedOn(START_DATE)
        );

        assertNotNull(saved.getCreatedAt());
    }

    // IT10 - Trainer assigned to multiple batches

    @Test
    void shouldAllowTrainerInMultipleBatches() {

        User admin = createUser(Role.ADMIN);
        Trainer trainer = createTrainer();

        Batch firstBatch = createBatch(admin);
        Batch secondBatch = createBatch(admin);

        persist(new TrainerBatch(
                trainer,
                firstBatch,
                START_DATE,
                null,
                admin
        ));

        persist(new TrainerBatch(
                trainer,
                secondBatch,
                START_DATE,
                null,
                admin
        ));

        Long trainerId = trainer.getId();

        entityManager.clear();

        Long count = entityManager.createQuery(
                """
                SELECT COUNT(tb)
                FROM TrainerBatch tb
                WHERE tb.trainer.id = :trainerId
                """,
                Long.class
        )
        .setParameter("trainerId", trainerId)
        .getSingleResult();

        assertEquals(2L, count.longValue());
    }

    // IT11 - Full-day leave persistence

    @Test
    void shouldPersistFullDayLeaveApplication() {

        Learner learner = createLearner();

        LeaveApplication leave = createLeave(
                learner,
                LeaveType.FULL_DAY
        );

        Long leaveId = leave.getId();

        entityManager.clear();

        LeaveApplication saved = entityManager.find(
                LeaveApplication.class,
                leaveId
        );

        assertNotNull(saved);

        assertEquals(
                learner.getId(),
                saved.getLearner().getId()
        );

        assertEquals(
                LeaveType.FULL_DAY,
                saved.getLeaveType()
        );

        assertEquals(
                LeaveStatus.PENDING,
                saved.getStatus()
        );

        assertEquals(
                LEAVE_DATE,
                saved.getFromDate()
        );

        assertEquals(
                LEAVE_DATE.plusDays(2),
                saved.getToDate()
        );

        assertTrue(saved.isPending());
        assertFalse(saved.isHalfDay());
        assertTrue(saved.coversDate(LEAVE_DATE));

        assertNotNull(saved.getSubmittedAt());
        assertNotNull(saved.getUpdatedAt());
        assertEquals(0L, saved.getVersion().longValue());
    }

    // IT12 - Half-day leave persistence

    @Test
    void shouldPersistHalfDayLeaveApplication() {

        Learner learner = createLearner();

        LeaveApplication leave = createLeave(
                learner,
                LeaveType.HALF_DAY
        );

        Long leaveId = leave.getId();

        entityManager.clear();

        LeaveApplication saved = entityManager.find(
                LeaveApplication.class,
                leaveId
        );

        assertEquals(
                LeaveType.HALF_DAY,
                saved.getLeaveType()
        );

        assertEquals(
                saved.getFromDate(),
                saved.getToDate()
        );

        assertTrue(saved.isHalfDay());
        assertTrue(saved.isPending());

        assertFalse(
                saved.coversDate(
                        LEAVE_DATE.plusDays(1)
                )
        );
    }

    // IT13 - Leave approval and version update

    @Test
    void shouldApproveLeaveAndIncrementVersion() {

        User admin = createUser(Role.ADMIN);
        Learner learner = createLearner();

        LeaveApplication leave = createLeave(
                learner,
                LeaveType.FULL_DAY
        );

        Long leaveId = leave.getId();
        Long originalVersion = leave.getVersion();

        leave.applyDecision(
                LeaveDecision.APPROVED
        );

        entityManager.flush();

        LeaveApproval approval = persist(
                new LeaveApproval(
                        leave,
                        admin,
                        LeaveDecision.APPROVED,
                        "Approved for integration test"
                )
        );

        Long approvalId = approval.getId();

        entityManager.clear();

        LeaveApplication savedLeave =
                entityManager.find(
                        LeaveApplication.class,
                        leaveId
                );

        LeaveApproval savedApproval =
                entityManager.find(
                        LeaveApproval.class,
                        approvalId
                );

        assertEquals(
                LeaveStatus.APPROVED,
                savedLeave.getStatus()
        );

        assertTrue(savedLeave.isApproved());

        assertEquals(
                originalVersion + 1,
                savedLeave.getVersion().longValue()
        );

        assertEquals(
                LeaveDecision.APPROVED,
                savedApproval.getDecision()
        );

        assertEquals(
                leaveId,
                savedApproval
                        .getLeaveApplication()
                        .getId()
        );

        assertEquals(
                admin.getId(),
                savedApproval.getReviewedBy().getId()
        );

        assertNotNull(savedApproval.getReviewedAt());
    }

    // IT14 - Leave rejection

    @Test
    void shouldRejectLeaveAndPersistHistory() {

        User admin = createUser(Role.ADMIN);
        Learner learner = createLearner();

        LeaveApplication leave = createLeave(
                learner,
                LeaveType.FULL_DAY
        );

        Long leaveId = leave.getId();

        leave.applyDecision(
                LeaveDecision.REJECTED
        );

        entityManager.flush();

        LeaveApproval approval = persist(
                new LeaveApproval(
                        leave,
                        admin,
                        LeaveDecision.REJECTED,
                        "Rejected for integration test"
                )
        );

        Long approvalId = approval.getId();

        entityManager.clear();

        LeaveApplication savedLeave =
                entityManager.find(
                        LeaveApplication.class,
                        leaveId
                );

        LeaveApproval savedApproval =
                entityManager.find(
                        LeaveApproval.class,
                        approvalId
                );

        assertEquals(
                LeaveStatus.REJECTED,
                savedLeave.getStatus()
        );

        assertFalse(savedLeave.isPending());
        assertFalse(savedLeave.isApproved());

        assertEquals(
                LeaveDecision.REJECTED,
                savedApproval.getDecision()
        );

        assertEquals(
                "Rejected for integration test",
                savedApproval.getRemarks()
        );
    }

    // IT15 - Cancel pending leave

    @Test
    void shouldCancelPendingLeaveApplication() {

        Learner learner = createLearner();

        LeaveApplication leave = createLeave(
                learner,
                LeaveType.FULL_DAY
        );

        Long leaveId = leave.getId();

        leave.cancel();

        entityManager.flush();
        entityManager.clear();

        LeaveApplication saved = entityManager.find(
                LeaveApplication.class,
                leaveId
        );

        assertEquals(
                LeaveStatus.CANCELLED,
                saved.getStatus()
        );

        assertFalse(saved.isPending());

        assertThrows(
                IllegalStateException.class,
                () -> saved.applyDecision(
                        LeaveDecision.APPROVED
                )
        );
    }
}