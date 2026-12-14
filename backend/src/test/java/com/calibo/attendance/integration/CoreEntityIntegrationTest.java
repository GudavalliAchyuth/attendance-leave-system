package com.calibo.attendance.integration;

import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.common.enums.BatchStatus;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.trainer.entity.Trainer;
import com.calibo.attendance.user.entity.User;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@ActiveProfiles("test")
@Transactional
class CoreEntityIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    private static final LocalDate START_DATE =
            LocalDate.of(2026, 12, 1);

    private static final LocalDate END_DATE =
            LocalDate.of(2027, 3, 31);

    @BeforeEach
    void verifyTestDatabase() {

        String databaseName = (String) entityManager
                .createNativeQuery(
                        "SELECT current_database()"
                )
                .getSingleResult();

        assertEquals(
                "attendance_test_db",
                databaseName,
                "Tests must run against the test database"
        );
    }

    // Reusable test user creation method

    private User createUser(Role role) {

        String suffix = UUID.randomUUID()
                .toString()
                .replace("-", "");

        User user = new User(
                "test_" + suffix,
                suffix + "@example.test",
                "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                "Integration Test User",
                null,
                role
        );

        entityManager.persist(user);
        entityManager.flush();

        return user;
    }

    // Reusable test batch creation method

    private Batch createBatch(User admin) {

        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        Batch batch = new Batch(
                "TEST-" + suffix,
                "Integration Test Batch",
                "Java Full Stack",
                START_DATE,
                END_DATE,
                new Short[]{1, 2, 3, 4, 5},
                admin
        );

        entityManager.persist(batch);
        entityManager.flush();

        return batch;
    }

    // IT01 - User persistence

    @Test
    void shouldPersistAndRetrieveUser() {

        User user = createUser(Role.ADMIN);

        Long userId = user.getId();
        String username = user.getUsername();

        assertNotNull(userId);
        assertNotNull(user.getCreatedAt());
        assertNotNull(user.getUpdatedAt());

        entityManager.clear();

        User savedUser = entityManager.find(
                User.class, userId
        );

        assertNotNull(savedUser);
        assertEquals(username, savedUser.getUsername());

        assertEquals(
                Role.ADMIN,
                savedUser.getRole()
        );

        assertTrue(savedUser.isActive());

        assertNotNull(savedUser.getCreatedAt());
        assertNotNull(savedUser.getUpdatedAt());
    }

    // IT02 - User update

    @Test
    void shouldUpdateUserDetails() {

        User user = createUser(Role.ADMIN);

        Long userId = user.getId();

        Instant originalCreatedAt =
                user.getCreatedAt();

        Instant originalUpdatedAt =
                user.getUpdatedAt();

        user.setFullName("Updated Test User");
        user.setActive(false);

        entityManager.flush();
        entityManager.clear();

        User updatedUser = entityManager.find(
                User.class, userId
        );

        assertNotNull(updatedUser);

        assertEquals(
                "Updated Test User",
                updatedUser.getFullName()
        );

        assertFalse(updatedUser.isActive());

        assertEquals(
                originalCreatedAt,
                updatedUser.getCreatedAt()
        );

        assertFalse(
                updatedUser.getUpdatedAt()
                        .isBefore(originalUpdatedAt)
        );
    }

    // IT03 - Learner persistence

    @Test
    void shouldPersistLearnerWithUserRelationship() {

        User user = createUser(Role.LEARNER);

        Learner learner = new Learner(
                user,
                "TEST-LRN-" + user.getId(),
                "Test Institution",
                START_DATE
        );

        entityManager.persist(learner);
        entityManager.flush();

        Long learnerId = learner.getId();
        Long userId = user.getId();

        entityManager.clear();

        Learner savedLearner = entityManager.find(
                Learner.class, learnerId
        );

        assertNotNull(savedLearner);

        assertEquals(
                userId,
                savedLearner.getUser().getId()
        );

        assertEquals(
                Role.LEARNER,
                savedLearner.getUserRole()
        );

        assertEquals(
                Role.LEARNER,
                savedLearner.getUser().getRole()
        );

        assertEquals(
                "Test Institution",
                savedLearner.getInstitution()
        );

        assertEquals(
                START_DATE,
                savedLearner.getEnrollmentDate()
        );

        assertNotNull(savedLearner.getCreatedAt());
        assertNotNull(savedLearner.getUpdatedAt());
    }

    // IT04 - Trainer persistence

    @Test
    void shouldPersistTrainerWithUserRelationship() {

        User user = createUser(Role.TRAINER);

        Trainer trainer = new Trainer(
                user,
                "TEST-TRN-" + user.getId(),
                "Java and Spring Boot",
                START_DATE
        );

        entityManager.persist(trainer);
        entityManager.flush();

        Long trainerId = trainer.getId();
        Long userId = user.getId();

        entityManager.clear();

        Trainer savedTrainer = entityManager.find(
                Trainer.class, trainerId
        );

        assertNotNull(savedTrainer);

        assertEquals(
                userId,
                savedTrainer.getUser().getId()
        );

        assertEquals(
                Role.TRAINER,
                savedTrainer.getUserRole()
        );

        assertEquals(
                Role.TRAINER,
                savedTrainer.getUser().getRole()
        );

        assertEquals(
                "Java and Spring Boot",
                savedTrainer.getSpecialization()
        );

        assertEquals(
                START_DATE,
                savedTrainer.getJoiningDate()
        );

        assertNotNull(savedTrainer.getCreatedAt());
        assertNotNull(savedTrainer.getUpdatedAt());
    }

    // IT05 - Batch and PostgreSQL array mapping

    @Test
    void shouldPersistBatchWithWorkingDaysArray() {

        User admin = createUser(Role.ADMIN);

        Batch batch = createBatch(admin);

        Long batchId = batch.getId();
        Long adminId = admin.getId();

        entityManager.clear();

        Batch savedBatch = entityManager.find(
                Batch.class, batchId
        );

        assertNotNull(savedBatch);

        assertEquals(
                "Integration Test Batch",
                savedBatch.getBatchName()
        );

        assertEquals(
                BatchStatus.ACTIVE,
                savedBatch.getStatus()
        );

        assertEquals(
                START_DATE,
                savedBatch.getStartDate()
        );

        assertEquals(
                END_DATE,
                savedBatch.getEndDate()
        );

        assertArrayEquals(
                new Short[]{1, 2, 3, 4, 5},
                savedBatch.getWorkingDays()
        );

        assertEquals(
                adminId,
                savedBatch.getCreatedBy().getId()
        );

        assertNotNull(savedBatch.getCreatedAt());
        assertNotNull(savedBatch.getUpdatedAt());
    }

    // IT06 - Batch update and array retrieval

    @Test
    void shouldUpdateBatchAndWorkingDays() {

        User admin = createUser(Role.ADMIN);

        Batch batch = createBatch(admin);

        Long batchId = batch.getId();

        batch.setBatchName("Updated Test Batch");

        batch.setWorkingDays(
                new Short[]{1, 2, 3, 4, 5, 6}
        );

        batch.setStatus(BatchStatus.COMPLETED);

        entityManager.flush();
        entityManager.clear();

        Batch updatedBatch = entityManager.find(
                Batch.class, batchId
        );

        assertNotNull(updatedBatch);

        assertEquals(
                "Updated Test Batch",
                updatedBatch.getBatchName()
        );

        assertEquals(
                BatchStatus.COMPLETED,
                updatedBatch.getStatus()
        );

        assertArrayEquals(
                new Short[]{1, 2, 3, 4, 5, 6},
                updatedBatch.getWorkingDays()
        );
    }
}