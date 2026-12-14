package com.calibo.attendance.integration;

import com.calibo.attendance.attendance.entity.Attendance;
import com.calibo.attendance.assignment.entity.LearnerBatch;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.common.enums.AttendanceStatus;
import com.calibo.attendance.common.enums.LeaveDecision;
import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.common.enums.LeaveType;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.leave.entity.LeaveApplication;
import com.calibo.attendance.leave.entity.LeaveApproval;
import com.calibo.attendance.user.entity.User;

import jakarta.persistence.EntityManager;
import jakarta.persistence.OptimisticLockException;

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
class OptimisticLockingIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    private static final LocalDate START_DATE =
            LocalDate.of(2026, 12, 1);

    private static final LocalDate END_DATE =
            LocalDate.of(2027, 3, 31);

    private static final LocalDate TEST_DATE =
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

    // Create fictional user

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

    // Create fictional learner

    private Learner createLearner() {

        User user = createUser(Role.LEARNER);

        return persist(new Learner(
                user,
                "TEST-LRN-" + user.getId(),
                "Test Institution",
                START_DATE
        ));
    }

    // Create fictional batch

    private Batch createBatch(User admin) {

        return persist(new Batch(
                "TEST-" + UUID.randomUUID(),
                "Integration Test Batch",
                "Java Full Stack",
                START_DATE,
                END_DATE,
                new Short[]{1, 2, 3, 4, 5},
                admin
        ));
    }

    // Create pending attendance

    private Attendance createAttendance(User admin) {

        Learner learner = createLearner();
        Batch batch = createBatch(admin);

        persist(new LearnerBatch(
                learner,
                batch,
                START_DATE,
                null,
                admin
        ));

        return persist(new Attendance(
                learner,
                batch,
                TEST_DATE
        ));
    }

    // Create pending leave

    private LeaveApplication createLeave() {

        Learner learner = createLearner();

        return persist(new LeaveApplication(
                learner,
                LeaveType.FULL_DAY,
                TEST_DATE,
                TEST_DATE,
                "Optimistic locking test",
                null
        ));
    }

    // IT46 - Attendance version increment

    @Test
    void shouldIncrementAttendanceVersion() {

        User admin = createUser(Role.ADMIN);

        Attendance attendance =
                createAttendance(admin);

        Long attendanceId = attendance.getId();

        long initialVersion =
                attendance.getVersion();

        attendance.markAttendance(
                AttendanceStatus.PRESENT,
                admin,
                "First attendance update"
        );

        entityManager.flush();

        assertEquals(
                initialVersion + 1,
                attendance.getVersion().longValue()
        );

        attendance.markAttendance(
                AttendanceStatus.LATE,
                admin,
                "Second attendance update"
        );

        entityManager.flush();
        entityManager.clear();

        Attendance saved = entityManager.find(
                Attendance.class,
                attendanceId
        );

        assertEquals(
                initialVersion + 2,
                saved.getVersion().longValue()
        );

        assertEquals(
                AttendanceStatus.LATE,
                saved.getStatus()
        );
    }

    // IT47 - Reject stale attendance update

    @Test
    void shouldRejectStaleAttendanceUpdate() {

        User firstAdmin = createUser(Role.ADMIN);
        User secondAdmin = createUser(Role.ADMIN);

        Attendance staleAttendance =
                createAttendance(firstAdmin);

        Long attendanceId =
                staleAttendance.getId();

        long originalVersion =
                staleAttendance.getVersion();

        // Detach the original version

        entityManager.detach(staleAttendance);

        assertFalse(
                entityManager.contains(staleAttendance)
        );

        // Load a separate managed copy

        Attendance currentAttendance =
                entityManager.find(
                        Attendance.class,
                        attendanceId
                );

        assertNotSame(
                staleAttendance,
                currentAttendance
        );

        // First administrator updates the record

        currentAttendance.markAttendance(
                AttendanceStatus.PRESENT,
                firstAdmin,
                "First administrator update"
        );

        entityManager.flush();

        assertEquals(
                originalVersion + 1,
                currentAttendance.getVersion().longValue()
        );

        // Second administrator uses outdated data

        staleAttendance.markAttendance(
                AttendanceStatus.ABSENT,
                secondAdmin,
                "Outdated administrator update"
        );

        assertEquals(
                originalVersion,
                staleAttendance.getVersion().longValue()
        );

        entityManager.clear();

        // Hibernate must reject the outdated version

        assertThrows(
                OptimisticLockException.class,
                () -> {
                    entityManager.merge(staleAttendance);
                    entityManager.flush();
                }
        );
    }

    // IT48 - Leave application version increment

    @Test
    void shouldIncrementLeaveApplicationVersion() {

        User admin = createUser(Role.ADMIN);

        LeaveApplication leave = createLeave();

        Long leaveId = leave.getId();

        long initialVersion = leave.getVersion();

        leave.applyDecision(
                LeaveDecision.APPROVED
        );

        entityManager.flush();

        persist(new LeaveApproval(
                leave,
                admin,
                LeaveDecision.APPROVED,
                "Approved for version testing"
        ));

        entityManager.clear();

        LeaveApplication saved =
                entityManager.find(
                        LeaveApplication.class,
                        leaveId
                );

        assertEquals(
                LeaveStatus.APPROVED,
                saved.getStatus()
        );

        assertEquals(
                initialVersion + 1,
                saved.getVersion().longValue()
        );
    }

    // IT49 - Reject stale leave decision

    @Test
    void shouldRejectStaleLeaveDecision() {

        User admin = createUser(Role.ADMIN);

        LeaveApplication staleLeave =
                createLeave();

        Long leaveId = staleLeave.getId();

        long originalVersion =
                staleLeave.getVersion();

        // Detach the original pending application

        entityManager.detach(staleLeave);

        // Load a separate managed copy

        LeaveApplication currentLeave =
                entityManager.find(
                        LeaveApplication.class,
                        leaveId
                );

        assertNotSame(staleLeave, currentLeave);

        // First decision approves the leave

        currentLeave.applyDecision(
                LeaveDecision.APPROVED
        );

        entityManager.flush();

        persist(new LeaveApproval(
                currentLeave,
                admin,
                LeaveDecision.APPROVED,
                "First administrator approval"
        ));

        assertEquals(
                originalVersion + 1,
                currentLeave.getVersion().longValue()
        );

        // Outdated copy attempts rejection

        assertTrue(staleLeave.isPending());

        staleLeave.applyDecision(
                LeaveDecision.REJECTED
        );

        assertEquals(
                originalVersion,
                staleLeave.getVersion().longValue()
        );

        entityManager.clear();

        // Conflicting outdated decision must fail

        assertThrows(
                OptimisticLockException.class,
                () -> {
                    entityManager.merge(staleLeave);
                    entityManager.flush();
                }
        );
    }
}