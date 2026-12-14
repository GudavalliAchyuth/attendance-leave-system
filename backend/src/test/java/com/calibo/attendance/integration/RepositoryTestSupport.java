package com.calibo.attendance.integration;

import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.trainer.entity.Trainer;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.assignment.entity.LearnerBatch;
import com.calibo.attendance.assignment.entity.TrainerBatch;
import com.calibo.attendance.attendance.entity.Attendance;
import com.calibo.attendance.leave.entity.LeaveApplication;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.enums.LeaveType;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@ActiveProfiles("test")
@Transactional
public abstract class RepositoryTestSupport {

    protected static final LocalDate START_DATE =
            LocalDate.of(2026, 12, 1);

    protected static final LocalDate END_DATE =
            LocalDate.of(2027, 3, 31);

    protected static final LocalDate TEST_DATE =
            LocalDate.of(2026, 12, 21);

    @Autowired
    protected EntityManager entityManager;

    @BeforeEach
    void verifyTestDatabase() {
        assertEquals(
                "attendance_test_db",
                entityManager.createNativeQuery(
                        "SELECT current_database()"
                ).getSingleResult()
        );
    }

    protected String uniqueCode() {
        return UUID.randomUUID()
                .toString()
                .replace("-", "");
    }

    protected <T> T persist(T entity) {
        entityManager.persist(entity);
        entityManager.flush();
        return entity;
    }

    protected void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    protected User createUser(Role role) {
        String code = uniqueCode();

        return persist(new User(
                "test_" + code,
                code + "@example.test",
                "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                "Test " + role.name(),
                null,
                role
        ));
    }

    protected User createAdmin() {
        return createUser(Role.ADMIN);
    }

    protected Learner createLearner() {
        return persist(new Learner(
                createUser(Role.LEARNER),
                "L_" + uniqueCode(),
                "Test Institution",
                START_DATE
        ));
    }

    protected Trainer createTrainer() {
        return persist(new Trainer(
                createUser(Role.TRAINER),
                "T_" + uniqueCode(),
                "Java",
                START_DATE
        ));
    }

    protected Batch createBatch(User admin) {
        return persist(new Batch(
                "B_" + uniqueCode(),
                "Test Batch",
                "Java Full Stack",
                START_DATE,
                END_DATE,
                new Short[]{1, 2, 3, 4, 5},
                admin
        ));
    }

    protected LearnerBatch assignLearner(
            Learner learner,
            Batch batch,
            User admin
    ) {
        return persist(new LearnerBatch(
                learner,
                batch,
                START_DATE,
                null,
                admin
        ));
    }

    protected TrainerBatch assignTrainer(
            Trainer trainer,
            Batch batch,
            User admin
    ) {
        return persist(new TrainerBatch(
                trainer,
                batch,
                START_DATE,
                null,
                admin
        ));
    }

    protected Attendance createAttendance(
            Learner learner,
            Batch batch,
            LocalDate date
    ) {
        return persist(new Attendance(
                learner,
                batch,
                date
        ));
    }

    protected LeaveApplication createLeave(
            Learner learner,
            LocalDate date
    ) {
        return persist(new LeaveApplication(
                learner,
                LeaveType.FULL_DAY,
                date,
                date,
                "Test leave request",
                null
        ));
    }
}