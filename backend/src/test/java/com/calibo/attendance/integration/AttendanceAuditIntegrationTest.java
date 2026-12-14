package com.calibo.attendance.integration;

import com.calibo.attendance.attendance.entity.Attendance;
import com.calibo.attendance.audit.entity.AttendanceAuditLog;
import com.calibo.attendance.assignment.entity.LearnerBatch;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.common.enums.AttendanceStatus;
import com.calibo.attendance.common.enums.LeaveDecision;
import com.calibo.attendance.common.enums.LeaveType;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.learner.entity.Learner;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@ActiveProfiles("test")
@Transactional
class AttendanceAuditIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    private static final LocalDate START_DATE =
            LocalDate.of(2026, 12, 1);

    private static final LocalDate END_DATE =
            LocalDate.of(2027, 3, 31);

    private static final LocalDate ATTENDANCE_DATE =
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
                ATTENDANCE_DATE
        ));
    }

    // Create approved leave

    private LeaveApplication createApprovedLeave(
            Learner learner,
            User admin,
            LeaveType leaveType
    ) {

        LeaveApplication leave = persist(
                new LeaveApplication(
                        learner,
                        leaveType,
                        ATTENDANCE_DATE,
                        ATTENDANCE_DATE,
                        "Integration test leave",
                        null
                )
        );

        leave.applyDecision(
                LeaveDecision.APPROVED
        );

        entityManager.flush();

        persist(new LeaveApproval(
                leave,
                admin,
                LeaveDecision.APPROVED,
                "Approved for testing"
        ));

        return leave;
    }

    // IT16 - Pending attendance persistence

    @Test
    void shouldPersistPendingAttendance() {

        User admin = createUser(Role.ADMIN);

        Attendance attendance =
                createAttendance(admin);

        Long attendanceId = attendance.getId();

        entityManager.clear();

        Attendance saved = entityManager.find(
                Attendance.class,
                attendanceId
        );

        assertNotNull(saved);

        assertEquals(
                AttendanceStatus.PENDING,
                saved.getStatus()
        );

        assertEquals(
                ATTENDANCE_DATE,
                saved.getAttendanceDate()
        );

        assertEquals(
                0,
                saved.getLeaveFraction()
                        .compareTo(BigDecimal.ZERO)
        );

        assertTrue(saved.isPending());
        assertFalse(saved.hasApprovedLeave());

        assertNull(saved.getMarkedBy());
        assertNull(saved.getLeaveApplication());

        assertNotNull(saved.getCreatedAt());
        assertNotNull(saved.getUpdatedAt());

        assertEquals(
                0L,
                saved.getVersion().longValue()
        );
    }

    // IT17 - Mark attendance as present

    @Test
    void shouldMarkAttendanceAsPresent() {

        User admin = createUser(Role.ADMIN);

        Attendance attendance =
                createAttendance(admin);

        Long attendanceId = attendance.getId();

        attendance.markAttendance(
                AttendanceStatus.PRESENT,
                admin,
                "Present for the session"
        );

        entityManager.flush();
        entityManager.clear();

        Attendance saved = entityManager.find(
                Attendance.class,
                attendanceId
        );

        assertEquals(
                AttendanceStatus.PRESENT,
                saved.getStatus()
        );

        assertEquals(
                admin.getId(),
                saved.getMarkedBy().getId()
        );

        assertEquals(
                "Present for the session",
                saved.getRemarks()
        );

        assertFalse(saved.isPending());
    }

    // IT18 - Attendance correction and version

    @Test
    void shouldCorrectAttendanceAndIncrementVersion() {

        User admin = createUser(Role.ADMIN);

        Attendance attendance =
                createAttendance(admin);

        attendance.markAttendance(
                AttendanceStatus.ABSENT,
                admin,
                "Initially marked absent"
        );

        entityManager.flush();

        Long attendanceId = attendance.getId();

        Long previousVersion =
                attendance.getVersion();

        attendance.markAttendance(
                AttendanceStatus.PRESENT,
                admin,
                "Corrected after verification"
        );

        entityManager.flush();
        entityManager.clear();

        Attendance saved = entityManager.find(
                Attendance.class,
                attendanceId
        );

        assertEquals(
                AttendanceStatus.PRESENT,
                saved.getStatus()
        );

        assertEquals(
                previousVersion + 1,
                saved.getVersion().longValue()
        );

        assertEquals(
                "Corrected after verification",
                saved.getRemarks()
        );
    }

    // IT19 - Approved full-day leave

    @Test
    void shouldApplyApprovedFullDayLeave() {

        User admin = createUser(Role.ADMIN);

        Attendance attendance =
                createAttendance(admin);

        LeaveApplication leave =
                createApprovedLeave(
                        attendance.getLearner(),
                        admin,
                        LeaveType.FULL_DAY
                );

        Long attendanceId = attendance.getId();
        Long leaveId = leave.getId();

        attendance.applyApprovedLeave(
                leave,
                admin
        );

        entityManager.flush();
        entityManager.clear();

        Attendance saved = entityManager.find(
                Attendance.class,
                attendanceId
        );

        assertEquals(
                AttendanceStatus.ON_LEAVE,
                saved.getStatus()
        );

        assertEquals(
                0,
                saved.getLeaveFraction()
                        .compareTo(new BigDecimal("1.0"))
        );

        assertEquals(
                leaveId,
                saved.getLeaveApplication().getId()
        );

        assertTrue(saved.hasApprovedLeave());
        assertTrue(saved.isFullDayLeave());
        assertFalse(saved.isHalfDayLeave());
    }

    // IT20 - Protect approved full-day leave

    @Test
    void shouldPreventOverwritingFullDayLeave() {

        User admin = createUser(Role.ADMIN);

        Attendance attendance =
                createAttendance(admin);

        LeaveApplication leave =
                createApprovedLeave(
                        attendance.getLearner(),
                        admin,
                        LeaveType.FULL_DAY
                );

        attendance.applyApprovedLeave(
                leave,
                admin
        );

        entityManager.flush();

        Long attendanceId = attendance.getId();

        entityManager.clear();

        Attendance saved = entityManager.find(
                Attendance.class,
                attendanceId
        );

        assertThrows(
                RuntimeException.class,
                () -> saved.markAttendance(
                        AttendanceStatus.ABSENT,
                        admin,
                        "Invalid overwrite"
                )
        );

        assertEquals(
                AttendanceStatus.ON_LEAVE,
                saved.getStatus()
        );

        assertTrue(saved.isFullDayLeave());
    }

    // IT21 - Approved half-day leave

    @Test
    void shouldApplyApprovedHalfDayLeave() {

        User admin = createUser(Role.ADMIN);

        Attendance attendance =
                createAttendance(admin);

        attendance.markAttendance(
                AttendanceStatus.PRESENT,
                admin,
                "Present for remaining half"
        );

        LeaveApplication leave =
                createApprovedLeave(
                        attendance.getLearner(),
                        admin,
                        LeaveType.HALF_DAY
                );

        Long attendanceId = attendance.getId();
        Long leaveId = leave.getId();

        attendance.applyApprovedLeave(
                leave,
                admin
        );

        entityManager.flush();
        entityManager.clear();

        Attendance saved = entityManager.find(
                Attendance.class,
                attendanceId
        );

        assertEquals(
                AttendanceStatus.PRESENT,
                saved.getStatus()
        );

        assertEquals(
                0,
                saved.getLeaveFraction()
                        .compareTo(new BigDecimal("0.5"))
        );

        assertEquals(
                leaveId,
                saved.getLeaveApplication().getId()
        );

        assertTrue(saved.hasApprovedLeave());
        assertTrue(saved.isHalfDayLeave());
        assertFalse(saved.isFullDayLeave());
    }

    // IT22 - JSONB audit snapshot persistence

    @Test
    void shouldPersistAttendanceAuditSnapshots() {

        User admin = createUser(Role.ADMIN);

        Attendance attendance =
                createAttendance(admin);

        attendance.markAttendance(
                AttendanceStatus.ABSENT,
                admin,
                "Initially absent"
        );

        entityManager.flush();

        AttendanceStatus oldStatus =
                attendance.getStatus();

        Map<String, Object> oldValues =
                AttendanceAuditLog.snapshot(attendance);

        attendance.markAttendance(
                AttendanceStatus.PRESENT,
                admin,
                "Corrected attendance"
        );

        entityManager.flush();

        AttendanceAuditLog auditLog = persist(
                new AttendanceAuditLog(
                        attendance,
                        oldStatus,
                        oldValues,
                        admin,
                        "Verified learner attendance"
                )
        );

        Long auditId = auditLog.getId();
        Long attendanceId = attendance.getId();

        entityManager.clear();

        AttendanceAuditLog saved =
                entityManager.find(
                        AttendanceAuditLog.class,
                        auditId
                );

        assertNotNull(saved);

        assertEquals(
                attendanceId,
                saved.getAttendance().getId()
        );

        assertEquals(
                AttendanceStatus.ABSENT,
                saved.getOldStatus()
        );

        assertEquals(
                AttendanceStatus.PRESENT,
                saved.getNewStatus()
        );

        assertEquals(
                "ABSENT",
                saved.getOldValues().get("status")
        );

        assertEquals(
                "PRESENT",
                saved.getNewValues().get("status")
        );

        assertEquals(
                "Initially absent",
                saved.getOldValues().get("remarks")
        );

        assertEquals(
                "Corrected attendance",
                saved.getNewValues().get("remarks")
        );

        assertEquals(
                ATTENDANCE_DATE.toString(),
                saved.getNewValues().get("attendanceDate")
        );

        assertEquals(
                admin.getId(),
                saved.getChangedBy().getId()
        );

        assertEquals(
                "Verified learner attendance",
                saved.getChangeReason()
        );

        assertNotNull(saved.getChangedAt());

        String jsonType = (String) entityManager
                .createNativeQuery("""
                        SELECT jsonb_typeof(new_values)
                        FROM public.attendance_audit_logs
                        WHERE id = :id
                        """)
                .setParameter("id", auditId)
                .getSingleResult();

        assertEquals("object", jsonType);
    }

    // IT23 - Prevent applying another learner's leave

    @Test
    void shouldRejectLeaveBelongingToAnotherLearner() {

        User admin = createUser(Role.ADMIN);

        Attendance attendance =
                createAttendance(admin);

        Learner anotherLearner = createLearner();

        LeaveApplication leave =
                createApprovedLeave(
                        anotherLearner,
                        admin,
                        LeaveType.FULL_DAY
                );

        assertThrows(
                IllegalArgumentException.class,
                () -> attendance.applyApprovedLeave(
                        leave,
                        admin
                )
        );

        assertTrue(attendance.isPending());
        assertFalse(attendance.hasApprovedLeave());
        assertNull(attendance.getLeaveApplication());
    }
}