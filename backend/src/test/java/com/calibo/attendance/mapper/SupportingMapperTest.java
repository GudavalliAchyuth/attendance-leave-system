package com.calibo.attendance.mapper;

import com.calibo.attendance.audit.entity.AttendanceAuditLog;
import com.calibo.attendance.audit.mapper.AttendanceAuditMapper;
import com.calibo.attendance.attendance.entity.Attendance;
import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.batch.mapper.BatchMapper;
import com.calibo.attendance.common.enums.*;
import com.calibo.attendance.holiday.entity.Holiday;
import com.calibo.attendance.holiday.mapper.HolidayMapper;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.notification.entity.Notification;
import com.calibo.attendance.notification.mapper.NotificationMapper;
import com.calibo.attendance.settings.entity.SystemSetting;
import com.calibo.attendance.settings.mapper.SystemSettingMapper;
import com.calibo.attendance.user.entity.User;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SupportingMapperTest {

    private final HolidayMapper holidayMapper =
            new HolidayMapper(new BatchMapper());

    private final NotificationMapper notificationMapper =
            new NotificationMapper();

    private final SystemSettingMapper settingMapper =
            new SystemSettingMapper();

    private final AttendanceAuditMapper auditMapper =
            new AttendanceAuditMapper();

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

    private Batch batch() {

        return new Batch(
                "BATCH001",
                "Java Batch",
                "Java Full Stack",
                DATE.minusDays(20),
                DATE.plusDays(90),
                new Short[]{1, 2, 3, 4, 5},
                user(Role.ADMIN)
        );
    }

    @Test
    void mapsGlobalHoliday() {

        Holiday holiday = new Holiday(
                "Global Holiday",
                DATE,
                null,
                "Holiday description",
                user(Role.ADMIN)
        );

        var response = holidayMapper.toResponse(holiday);

        assertEquals(
                "Global Holiday",
                response.holidayName()
        );

        assertEquals(DATE, response.holidayDate());
        assertTrue(response.globalHoliday());
        assertNull(response.batch());
    }

    @Test
    void mapsBatchSpecificHoliday() {

        Holiday holiday = new Holiday(
                "Batch Holiday",
                DATE,
                batch(),
                null,
                user(Role.ADMIN)
        );

        var response = holidayMapper.toResponse(holiday);

        assertFalse(response.globalHoliday());
        assertNotNull(response.batch());

        assertEquals(
                "BATCH001",
                response.batch().batchCode()
        );
    }

    @Test
    void mapsHolidayDescription() {

        Holiday holiday = new Holiday(
                "Holiday",
                DATE,
                null,
                "Scheduled holiday",
                user(Role.ADMIN)
        );

        assertEquals(
                "Scheduled holiday",
                holidayMapper.toResponse(
                        holiday
                ).description()
        );
    }

    @Test
    void mapsHolidayCreator() {

        Holiday holiday = new Holiday(
                "Holiday",
                DATE,
                null,
                null,
                user(Role.ADMIN)
        );

        assertEquals(
                "Test User",
                holidayMapper.toResponse(
                        holiday
                ).createdByName()
        );
    }

    @Test
    void mapsUnreadNotification() {

        Notification notification = new Notification(
                user(Role.LEARNER),
                "Attendance Updated",
                "Your attendance has been updated.",
                NotificationType.ATTENDANCE
        );

        var response =
                notificationMapper.toResponse(notification);

        assertEquals(
                "Attendance Updated",
                response.title()
        );

        assertEquals(
                NotificationType.ATTENDANCE,
                response.type()
        );

        assertFalse(response.read());
        assertNull(response.readAt());
    }

    @Test
    void mapsReadNotification() {

        Notification notification =
                mock(Notification.class);

        Instant readAt =
                Instant.parse("2026-12-21T10:00:00Z");

        when(notification.getId()).thenReturn(1L);
        when(notification.getTitle()).thenReturn("Test");
        when(notification.getMessage()).thenReturn("Message");

        when(notification.getType())
                .thenReturn(NotificationType.SYSTEM);

        when(notification.isRead()).thenReturn(true);
        when(notification.getReadAt()).thenReturn(readAt);

        var response =
                notificationMapper.toResponse(notification);

        assertTrue(response.read());
        assertEquals(readAt, response.readAt());
    }

    @Test
    void mapsNotificationMessage() {

        Notification notification = new Notification(
                user(Role.LEARNER),
                "Leave Approved",
                "Your leave application was approved.",
                NotificationType.LEAVE
        );

        var response =
                notificationMapper.toResponse(notification);

        assertEquals(
                "Your leave application was approved.",
                response.message()
        );
    }

    @Test
    void mapsNotificationSummary() {

        var response =
                notificationMapper.toSummary(10, 4);

        assertNotNull(response);

        assertEquals(
                notificationMapper.toSummary(10, 4),
                response
        );

        assertNotEquals(
                notificationMapper.toSummary(10, 0),
                response
        );
    }

    @Test
    void acceptsEmptyNotificationSummary() {

        assertNotNull(
                notificationMapper.toSummary(0, 0)
        );
    }

    @Test
    void rejectsNegativeNotificationTotal() {

        assertThrows(
                IllegalArgumentException.class,
                () -> notificationMapper.toSummary(-1, 0)
        );
    }

    @Test
    void rejectsNegativeUnreadCount() {

        assertThrows(
                IllegalArgumentException.class,
                () -> notificationMapper.toSummary(10, -1)
        );
    }

    @Test
    void rejectsUnreadCountAboveTotal() {

        assertThrows(
                IllegalArgumentException.class,
                () -> notificationMapper.toSummary(5, 6)
        );
    }

    @Test
    void mapsNumericSystemSetting() {

        SystemSetting setting = new SystemSetting(
                "attendance.correction_window_days",
                3,
                "Correction window",
                null
        );

        var response = settingMapper.toResponse(setting);

        assertEquals(
                "attendance.correction_window_days",
                response.settingKey()
        );

        assertEquals(3, response.settingValue());
        assertNull(response.updatedById());
    }

    @Test
    void mapsBooleanSystemSetting() {

        SystemSetting setting = new SystemSetting(
                "notifications.enabled",
                true,
                "Notification policy",
                user(Role.ADMIN)
        );

        var response = settingMapper.toResponse(setting);

        assertEquals(true, response.settingValue());

        assertEquals(
                "Test User",
                response.updatedByName()
        );
    }

    @Test
    void mapsArraySystemSetting() {

        SystemSetting setting = new SystemSetting(
                "batch.default_working_days",
                List.of(1, 2, 3, 4, 5),
                "Default working days",
                null
        );

        assertEquals(
                List.of(1, 2, 3, 4, 5),
                settingMapper.toResponse(
                        setting
                ).settingValue()
        );
    }

    @Test
    void mapsApplicationSettings() {

        var response =
                settingMapper.toApplicationSettings(
                        "Asia/Kolkata",
                        3,
                        true,
                        List.of(1, 2, 3, 4, 5),
                        false,
                        false,
                        true
                );

        assertEquals("Asia/Kolkata", response.timezone());

        assertEquals(
                List.of(1, 2, 3, 4, 5),
                response.defaultWorkingDays()
        );

        assertTrue(response.allowMultipleTrainers());
        assertFalse(response.trainerApprovalEnabled());
        assertTrue(response.notificationsEnabled());
    }

    @Test
    void mapsAttendanceAuditStatusChanges() {

        User admin = user(Role.ADMIN);

        Learner learner = new Learner(
                user(Role.LEARNER),
                "LRN001",
                "Test Institution",
                DATE
        );

        Attendance attendance = new Attendance(
                learner,
                batch(),
                DATE
        );

        attendance.markAttendance(
                AttendanceStatus.ABSENT,
                admin,
                null
        );

        Map<String, Object> oldValues =
                AttendanceAuditLog.snapshot(attendance);

        attendance.markAttendance(
                AttendanceStatus.PRESENT,
                admin,
                "Verified"
        );

        AttendanceAuditLog audit = new AttendanceAuditLog(
                attendance,
                AttendanceStatus.ABSENT,
                oldValues,
                admin,
                "Corrected attendance"
        );

        var response = auditMapper.toResponse(audit);

        assertEquals(
                AttendanceStatus.ABSENT,
                response.oldStatus()
        );

        assertEquals(
                AttendanceStatus.PRESENT,
                response.newStatus()
        );

        assertEquals(
                "Corrected attendance",
                response.changeReason()
        );
    }

    @Test
    void mapsAuditSnapshots() {

        User admin = user(Role.ADMIN);

        Learner learner = new Learner(
                user(Role.LEARNER),
                "LRN001",
                null,
                DATE
        );

        Attendance attendance = new Attendance(
                learner,
                batch(),
                DATE
        );

        attendance.markAttendance(
                AttendanceStatus.ABSENT,
                admin,
                null
        );

        Map<String, Object> oldValues =
                AttendanceAuditLog.snapshot(attendance);

        attendance.markAttendance(
                AttendanceStatus.LATE,
                admin,
                "Updated"
        );

        AttendanceAuditLog audit = new AttendanceAuditLog(
                attendance,
                AttendanceStatus.ABSENT,
                oldValues,
                admin,
                "Correction"
        );

        var response = auditMapper.toResponse(audit);

        assertEquals(
                "ABSENT",
                response.oldValues().get("status")
        );

        assertEquals(
                "LATE",
                response.newValues().get("status")
        );
    }

    @Test
    void rejectsNullHoliday() {

        assertThrows(
                NullPointerException.class,
                () -> holidayMapper.toResponse(null)
        );
    }

    @Test
    void rejectsNullNotification() {

        assertThrows(
                NullPointerException.class,
                () -> notificationMapper.toResponse(null)
        );
    }

    @Test
    void rejectsNullSystemSetting() {

        assertThrows(
                NullPointerException.class,
                () -> settingMapper.toResponse(null)
        );
    }

    @Test
    void rejectsNullAuditLog() {

        assertThrows(
                NullPointerException.class,
                () -> auditMapper.toResponse(null)
        );
    }
}