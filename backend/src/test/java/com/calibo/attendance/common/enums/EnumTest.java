package com.calibo.attendance.common.enums;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EnumTest {

    @Test
    void shouldContainExpectedRoles() {
        assertArrayEquals(
                new Role[]{
                        Role.ADMIN,
                        Role.TRAINER,
                        Role.LEARNER
                },
                Role.values()
        );
    }

    @Test
    void shouldContainExpectedBatchStatuses() {
        assertArrayEquals(
                new BatchStatus[]{
                        BatchStatus.ACTIVE,
                        BatchStatus.COMPLETED,
                        BatchStatus.INACTIVE
                },
                BatchStatus.values()
        );
    }

    @Test
    void shouldContainExpectedAttendanceStatuses() {
        assertArrayEquals(
                new AttendanceStatus[]{
                        AttendanceStatus.PRESENT,
                        AttendanceStatus.ABSENT,
                        AttendanceStatus.LATE,
                        AttendanceStatus.ON_LEAVE,
                        AttendanceStatus.PENDING
                },
                AttendanceStatus.values()
        );
    }

    @Test
    void shouldContainExpectedLeaveTypes() {
        assertArrayEquals(
                new LeaveType[]{
                        LeaveType.FULL_DAY,
                        LeaveType.HALF_DAY
                },
                LeaveType.values()
        );
    }

    @Test
    void shouldContainExpectedLeaveStatuses() {
        assertArrayEquals(
                new LeaveStatus[]{
                        LeaveStatus.PENDING,
                        LeaveStatus.APPROVED,
                        LeaveStatus.REJECTED,
                        LeaveStatus.CANCELLED
                },
                LeaveStatus.values()
        );
    }

    @Test
    void shouldContainExpectedLeaveDecisions() {
        assertArrayEquals(
                new LeaveDecision[]{
                        LeaveDecision.APPROVED,
                        LeaveDecision.REJECTED
                },
                LeaveDecision.values()
        );
    }

    @Test
    void shouldContainExpectedNotificationTypes() {
        assertArrayEquals(
                new NotificationType[]{
                        NotificationType.ATTENDANCE,
                        NotificationType.LEAVE,
                        NotificationType.BATCH,
                        NotificationType.ACCOUNT,
                        NotificationType.SYSTEM
                },
                NotificationType.values()
        );
    }

    @Test
    void shouldRejectInvalidRole() {
        assertThrows(
                IllegalArgumentException.class,
                () -> Role.valueOf("MANAGER")
        );
    }

    @Test
    void shouldRejectInvalidAttendanceStatus() {
        assertThrows(
                IllegalArgumentException.class,
                () -> AttendanceStatus.valueOf("UNKNOWN")
        );
    }

    @Test
    void shouldConvertValidStringToEnum() {
        assertEquals(
                AttendanceStatus.PRESENT,
                AttendanceStatus.valueOf("PRESENT")
        );
    }
}