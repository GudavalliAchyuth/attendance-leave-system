package com.calibo.attendance.mapper;

import com.calibo.attendance.assignment.entity.*;
import com.calibo.attendance.assignment.mapper.AssignmentMapper;
import com.calibo.attendance.attendance.entity.Attendance;
import com.calibo.attendance.attendance.mapper.AttendanceMapper;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.batch.mapper.BatchMapper;
import com.calibo.attendance.common.enums.*;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.learner.mapper.LearnerMapper;
import com.calibo.attendance.trainer.entity.Trainer;
import com.calibo.attendance.trainer.mapper.TrainerMapper;
import com.calibo.attendance.leave.entity.*;
import com.calibo.attendance.leave.mapper.LeaveMapper;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.mapper.UserMapper;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class OperationalMapperTest {

    private final UserMapper userMapper =
            new UserMapper();

    private final LearnerMapper learnerMapper =
            new LearnerMapper(userMapper);

    private final TrainerMapper trainerMapper =
            new TrainerMapper(userMapper);

    private final BatchMapper batchMapper =
            new BatchMapper();

    private final AssignmentMapper assignmentMapper =
            new AssignmentMapper(
                    learnerMapper,
                    trainerMapper,
                    batchMapper
            );

    private final AttendanceMapper attendanceMapper =
            new AttendanceMapper(
                    learnerMapper,
                    batchMapper
            );

    private final LeaveMapper leaveMapper =
            new LeaveMapper(learnerMapper);

    private static final LocalDate START =
            LocalDate.of(2026, 12, 1);

    private static final LocalDate END =
            LocalDate.of(2027, 3, 31);

    private static final LocalDate DATE =
            LocalDate.of(2026, 12, 21);

    private User user(Role role) {

        return new User(
                "test_user",
                "test@example.com",
                "dummy-hash",
                "Test User",
                null,
                role
        );
    }

    private Learner learner() {

        return new Learner(
                user(Role.LEARNER),
                "LRN001",
                "Test Institution",
                START
        );
    }

    private Trainer trainer() {

        return new Trainer(
                user(Role.TRAINER),
                "TRN001",
                "Java",
                START
        );
    }

    private Batch batch() {

        return new Batch(
                "BATCH001",
                "Java Batch",
                "Java Full Stack",
                START,
                END,
                new Short[]{1, 2, 3, 4, 5},
                user(Role.ADMIN)
        );
    }

    private Attendance attendance() {

        return new Attendance(
                learner(),
                batch(),
                DATE
        );
    }

    private LeaveApplication leave(
            LeaveType type,
            LocalDate from,
            LocalDate to,
            String documentKey
    ) {

        return new LeaveApplication(
                learner(),
                type,
                from,
                to,
                "Personal reason",
                documentKey
        );
    }

    @Test
    void mapsCurrentLearnerAssignment() {

        LearnerBatch assignment = new LearnerBatch(
                learner(),
                batch(),
                START,
                null,
                user(Role.ADMIN)
        );

        var response =
                assignmentMapper.toLearnerResponse(
                        assignment,
                        DATE
                );

        assertTrue(response.openEnded());
        assertTrue(response.currentlyAssigned());

        assertEquals(
                "LRN001",
                response.learner().learnerCode()
        );

        assertEquals(
                "BATCH001",
                response.batch().batchCode()
        );
    }

    @Test
    void mapsHistoricalLearnerAssignment() {

        LearnerBatch assignment = new LearnerBatch(
                learner(),
                batch(),
                START,
                DATE.minusDays(1),
                user(Role.ADMIN)
        );

        var response =
                assignmentMapper.toLearnerResponse(
                        assignment,
                        DATE
                );

        assertFalse(response.openEnded());
        assertFalse(response.currentlyAssigned());
    }

    @Test
    void mapsFutureLearnerAssignment() {

        LearnerBatch assignment = new LearnerBatch(
                learner(),
                batch(),
                DATE.plusDays(1),
                null,
                user(Role.ADMIN)
        );

        var response =
                assignmentMapper.toLearnerResponse(
                        assignment,
                        DATE
                );

        assertTrue(response.openEnded());
        assertFalse(response.currentlyAssigned());
    }

    @Test
    void assignmentEndDateIsInclusive() {

        LearnerBatch assignment = new LearnerBatch(
                learner(),
                batch(),
                START,
                DATE,
                user(Role.ADMIN)
        );

        assertTrue(
                assignmentMapper.toLearnerResponse(
                        assignment,
                        DATE
                ).currentlyAssigned()
        );
    }

    @Test
    void mapsCurrentTrainerAssignment() {

        TrainerBatch assignment = new TrainerBatch(
                trainer(),
                batch(),
                START,
                null,
                user(Role.ADMIN)
        );

        var response =
                assignmentMapper.toTrainerResponse(
                        assignment,
                        DATE
                );

        assertTrue(response.currentlyAssigned());
        assertTrue(response.openEnded());

        assertEquals(
                "TRN001",
                response.trainer().trainerCode()
        );
    }

    @Test
    void mapsHistoricalTrainerAssignment() {

        TrainerBatch assignment = new TrainerBatch(
                trainer(),
                batch(),
                START,
                DATE.minusDays(1),
                user(Role.ADMIN)
        );

        var response =
                assignmentMapper.toTrainerResponse(
                        assignment,
                        DATE
                );

        assertFalse(response.currentlyAssigned());
        assertFalse(response.openEnded());
    }

    @Test
    void mapsPendingAttendance() {

        var response = attendanceMapper.toResponse(
                attendance()
        );

        assertEquals(
                AttendanceStatus.PENDING,
                response.status()
        );

        assertEquals(DATE, response.attendanceDate());

        assertEquals(
                new BigDecimal("0.0"),
                response.leaveFraction()
        );
    }

    @Test
    void mapsPresentAttendance() {

        Attendance attendance = attendance();

        attendance.markAttendance(
                AttendanceStatus.PRESENT,
                user(Role.TRAINER),
                "Verified"
        );

        var response =
                attendanceMapper.toResponse(attendance);

        assertEquals(
                AttendanceStatus.PRESENT,
                response.status()
        );

        assertEquals("Verified", response.remarks());
        assertEquals("Test User", response.markedByName());
    }

    @Test
    void mapsAbsentAttendance() {

        Attendance attendance = attendance();

        attendance.markAttendance(
                AttendanceStatus.ABSENT,
                user(Role.TRAINER),
                null
        );

        assertEquals(
                AttendanceStatus.ABSENT,
                attendanceMapper.toResponse(
                        attendance
                ).status()
        );
    }

    @Test
    void mapsLateAttendance() {

        Attendance attendance = attendance();

        attendance.markAttendance(
                AttendanceStatus.LATE,
                user(Role.TRAINER),
                "Late arrival"
        );

        assertEquals(
                AttendanceStatus.LATE,
                attendanceMapper.toResponse(
                        attendance
                ).status()
        );
    }

    @Test
    void mapsVirtualPendingAttendance() {

        var response =
                attendanceMapper.toPendingResponse(
                        learner(),
                        batch(),
                        DATE
                );

        assertNull(response.id());
        assertNull(response.version());
        assertNull(response.createdAt());
        assertNull(response.updatedAt());

        assertEquals(
                AttendanceStatus.PENDING,
                response.status()
        );

        assertEquals(DATE, response.attendanceDate());
    }

    @Test
    void mapsVirtualPendingLearnerAndBatch() {

        var response =
                attendanceMapper.toPendingResponse(
                        learner(),
                        batch(),
                        DATE
                );

        assertEquals(
                "LRN001",
                response.learner().learnerCode()
        );

        assertEquals(
                "BATCH001",
                response.batch().batchCode()
        );
    }

    @Test
    void mapsAttendanceWithoutMarker() {

        var response = attendanceMapper.toResponse(
                attendance()
        );

        assertNull(response.markedById());
        assertNull(response.markedByName());
    }

    @Test
    void mapsAttendanceWithoutLeave() {

        var response = attendanceMapper.toResponse(
                attendance()
        );

        assertNull(response.leaveApplicationId());
    }

    @Test
    void mapsFullDayLeave() {

        LeaveApplication application = leave(
                LeaveType.FULL_DAY,
                DATE,
                DATE.plusDays(2),
                null
        );

        var response = leaveMapper.toResponse(
                application,
                null,
                new BigDecimal("3.0"),
                true
        );

        assertEquals(
                LeaveType.FULL_DAY,
                response.leaveType()
        );

        assertEquals(3L, response.calendarDays());

        assertEquals(
                new BigDecimal("3.0"),
                response.requestedLeaveDays()
        );

        assertEquals(LeaveStatus.PENDING, response.status());
        assertTrue(response.cancellable());
    }

    @Test
    void mapsHalfDayLeave() {

        LeaveApplication application = leave(
                LeaveType.HALF_DAY,
                DATE,
                DATE,
                null
        );

        var response = leaveMapper.toResponse(
                application,
                null,
                new BigDecimal("0.5"),
                true
        );

        assertEquals(1L, response.calendarDays());

        assertEquals(
                new BigDecimal("0.5"),
                response.requestedLeaveDays()
        );
    }

    @Test
    void mapsSupportingDocumentAvailability() {

        LeaveApplication application = leave(
                LeaveType.FULL_DAY,
                DATE,
                DATE,
                "internal-document-key"
        );

        var response = leaveMapper.toResponse(
                application,
                null,
                BigDecimal.ONE,
                true
        );

        assertTrue(response.supportingDocumentAvailable());
    }

    @Test
    void mapsLeaveWithoutDocument() {

        LeaveApplication application = leave(
                LeaveType.FULL_DAY,
                DATE,
                DATE,
                null
        );

        var response = leaveMapper.toResponse(
                application,
                null,
                BigDecimal.ONE,
                true
        );

        assertFalse(response.supportingDocumentAvailable());
    }

    @Test
    void mapsApprovedLeave() {

        LeaveApplication application = leave(
                LeaveType.FULL_DAY,
                DATE,
                DATE,
                null
        );

        application.applyDecision(
                LeaveDecision.APPROVED
        );

        LeaveApproval approval = new LeaveApproval(
                application,
                user(Role.ADMIN),
                LeaveDecision.APPROVED,
                "Approved"
        );

        var response = leaveMapper.toResponse(
                application,
                approval,
                BigDecimal.ONE,
                true
        );

        assertEquals(
                LeaveStatus.APPROVED,
                response.status()
        );

        assertFalse(response.cancellable());
        assertNotNull(response.approval());

        assertEquals(
                LeaveDecision.APPROVED,
                response.approval().decision()
        );
    }

    @Test
    void mapsRejectedLeave() {

        LeaveApplication application = leave(
                LeaveType.FULL_DAY,
                DATE,
                DATE,
                null
        );

        application.applyDecision(
                LeaveDecision.REJECTED
        );

        LeaveApproval approval = new LeaveApproval(
                application,
                user(Role.ADMIN),
                LeaveDecision.REJECTED,
                "Insufficient information"
        );

        var response = leaveMapper.toResponse(
                application,
                approval,
                BigDecimal.ONE,
                true
        );

        assertEquals(
                LeaveStatus.REJECTED,
                response.status()
        );

        assertFalse(response.cancellable());
    }

    @Test
    void mapsCancelledLeave() {

        LeaveApplication application = leave(
                LeaveType.FULL_DAY,
                DATE,
                DATE,
                null
        );

        application.cancel();

        var response = leaveMapper.toResponse(
                application,
                null,
                BigDecimal.ONE,
                true
        );

        assertEquals(
                LeaveStatus.CANCELLED,
                response.status()
        );

        assertFalse(response.cancellable());
    }

    @Test
    void respectsServiceCancellationPermission() {

        LeaveApplication application = leave(
                LeaveType.FULL_DAY,
                DATE,
                DATE,
                null
        );

        var response = leaveMapper.toResponse(
                application,
                null,
                BigDecimal.ONE,
                false
        );

        assertFalse(response.cancellable());
    }

    @Test
    void mapsLeaveReviewerDetails() {

        LeaveApplication application = leave(
                LeaveType.FULL_DAY,
                DATE,
                DATE,
                null
        );

        application.applyDecision(
                LeaveDecision.APPROVED
        );

        LeaveApproval approval = new LeaveApproval(
                application,
                user(Role.ADMIN),
                LeaveDecision.APPROVED,
                "Verified"
        );

        var response =
                leaveMapper.toApprovalResponse(approval);

        assertEquals(Role.ADMIN, response.reviewerRole());
        assertEquals("Test User", response.reviewedByName());
        assertEquals("Verified", response.remarks());
    }

    @Test
    void rejectsNullAttendance() {

        assertThrows(
                NullPointerException.class,
                () -> attendanceMapper.toResponse(null)
        );
    }

    @Test
    void rejectsNullLeaveApplication() {

        assertThrows(
                NullPointerException.class,
                () -> leaveMapper.toResponse(
                        null,
                        null,
                        BigDecimal.ONE,
                        false
                )
        );
    }
}