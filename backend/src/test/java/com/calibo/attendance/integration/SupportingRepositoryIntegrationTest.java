package com.calibo.attendance.integration;

import com.calibo.attendance.holiday.entity.Holiday;
import com.calibo.attendance.holiday.repository.HolidayRepository;
import com.calibo.attendance.notification.entity.Notification;
import com.calibo.attendance.notification.repository.NotificationRepository;
import com.calibo.attendance.settings.entity.SystemSetting;
import com.calibo.attendance.settings.repository.SystemSettingRepository;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.enums.NotificationType;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SupportingRepositoryIntegrationTest
        extends RepositoryTestSupport {

    @Autowired
    private HolidayRepository holidayRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private SystemSettingRepository settingRepository;

    @Test
    void retrieveGlobalHoliday() {
        var admin = createAdmin();

        persist(new Holiday(
                "Global Holiday",
                TEST_DATE,
                null,
                "Test holiday",
                admin
        ));

        assertTrue(
                holidayRepository.findByHolidayDateAndBatchIsNull(
                        TEST_DATE
                ).isPresent()
        );

        assertTrue(
                holidayRepository.existsByHolidayDateAndBatchIsNull(
                        TEST_DATE
                )
        );
    }

    @Test
    void retrieveBatchSpecificHoliday() {
        var admin = createAdmin();
        var batch = createBatch(admin);

        persist(new Holiday(
                "Batch Holiday",
                TEST_DATE,
                batch,
                null,
                admin
        ));

        assertTrue(
                holidayRepository.findByHolidayDateAndBatch_Id(
                        TEST_DATE, batch.getId()
                ).isPresent()
        );
    }

    @Test
    void retrieveApplicableHolidays() {
        var admin = createAdmin();

        var batch = createBatch(admin);
        var another = createBatch(admin);

        persist(new Holiday(
                "Global Holiday",
                TEST_DATE,
                null,
                null,
                admin
        ));

        persist(new Holiday(
                "Batch Holiday",
                TEST_DATE.plusDays(1),
                batch,
                null,
                admin
        ));

        persist(new Holiday(
                "Other Batch Holiday",
                TEST_DATE.plusDays(2),
                another,
                null,
                admin
        ));

        assertEquals(
                2,
                holidayRepository.findApplicableHolidays(
                        batch.getId(),
                        TEST_DATE,
                        TEST_DATE.plusDays(2)
                ).size()
        );
    }

    @Test
    void avoidDuplicateHolidayDates() {
        var admin = createAdmin();
        var batch = createBatch(admin);

        persist(new Holiday(
                "Global Holiday",
                TEST_DATE,
                null,
                null,
                admin
        ));

        persist(new Holiday(
                "Batch Holiday",
                TEST_DATE,
                batch,
                null,
                admin
        ));

        assertEquals(
                List.of(TEST_DATE),
                holidayRepository.findApplicableHolidayDates(
                        batch.getId(),
                        TEST_DATE,
                        TEST_DATE
                )
        );

        assertEquals(
                2,
                holidayRepository.countApplicableHolidaysOnDate(
                        batch.getId(), TEST_DATE
                )
        );
    }

    @Test
    void retrieveUserNotifications() {
        var user = createUser(Role.LEARNER);

        persist(new Notification(
                user,
                "Attendance",
                "Attendance updated",
                NotificationType.ATTENDANCE
        ));

        assertEquals(
                1,
                notificationRepository
                        .findByUser_IdOrderByCreatedAtDescIdDesc(
                                user.getId(),
                                PageRequest.of(0, 10)
                        ).getTotalElements()
        );

        assertEquals(
                1,
                notificationRepository.countByUser_IdAndReadFalse(
                        user.getId()
                )
        );
    }

    @Test
    void verifyNotificationOwnership() {
        var owner = createUser(Role.LEARNER);
        var another = createUser(Role.LEARNER);

        var notification = persist(new Notification(
                owner,
                "Leave",
                "Leave updated",
                NotificationType.LEAVE
        ));

        assertTrue(
                notificationRepository.findByIdAndUser_Id(
                        notification.getId(), owner.getId()
                ).isPresent()
        );

        assertTrue(
                notificationRepository.findByIdAndUser_Id(
                        notification.getId(), another.getId()
                ).isEmpty()
        );
    }

    @Test
    void markSingleNotificationAsRead() {
        var user = createUser(Role.LEARNER);

        var notification = persist(new Notification(
                user,
                "System",
                "System update",
                NotificationType.SYSTEM
        ));

        Instant readAt =
                notification.getCreatedAt().plusSeconds(1);

        assertEquals(
                1,
                notificationRepository.markAsRead(
                        notification.getId(),
                        user.getId(),
                        readAt
                )
        );

        assertEquals(
                0,
                notificationRepository.markAsRead(
                        notification.getId(),
                        user.getId(),
                        readAt
                )
        );

        assertEquals(
                0,
                notificationRepository.countByUser_IdAndReadFalse(
                        user.getId()
                )
        );
    }

    @Test
    void markAllNotificationsWithoutAffectingOtherUsers() {
        var user = createUser(Role.LEARNER);
        var another = createUser(Role.LEARNER);

        var first = persist(new Notification(
                user, "First", "Message",
                NotificationType.SYSTEM
        ));

        persist(new Notification(
                user, "Second", "Message",
                NotificationType.SYSTEM
        ));

        persist(new Notification(
                another, "Other", "Message",
                NotificationType.SYSTEM
        ));

        assertEquals(
                2,
                notificationRepository.markAllAsRead(
                        user.getId(),
                        first.getCreatedAt().plusSeconds(1)
                )
        );

        assertEquals(
                0,
                notificationRepository.countByUser_IdAndReadFalse(
                        user.getId()
                )
        );

        assertEquals(
                1,
                notificationRepository.countByUser_IdAndReadFalse(
                        another.getId()
                )
        );
    }

    @Test
    void retrieveDefaultSystemSettings() {
        assertEquals(
                8,
                settingRepository.findAllByOrderBySettingKeyAsc()
                        .size()
        );

        assertEquals(
                75,
                settingRepository.findById("attendance.warning_target_percent")
                        .orElseThrow().getSettingValue()
        );

        assertTrue(
                settingRepository.findById(
                        "application.timezone"
                ).isPresent()
        );
    }

    @Test
    void retrieveSettingsByPrefix() {
        assertEquals(
                2,
                settingRepository
                        .findBySettingKeyStartingWithOrderBySettingKeyAsc(
                                "leave."
                        ).size()
        );
    }

    @Test
    void retrieveSettingsByMultipleKeys() {
        assertEquals(
                2,
                settingRepository.findBySettingKeyIn(
                        List.of(
                                "application.timezone",
                                "notifications.enabled"
                        )
                ).size()
        );
    }

    @Test
    void updateSettingWithWriteLock() {
        var admin = createAdmin();

        String key = "test." + uniqueCode();

        persist(new SystemSetting(
                key,
                true,
                "Temporary setting",
                admin
        ));

        flushAndClear();

        var setting = settingRepository.findByKeyForUpdate(
                key
        ).orElseThrow();

        setting.updateValue(false, admin);

        flushAndClear();

        assertEquals(
                Boolean.FALSE,
                settingRepository.findById(key)
                        .orElseThrow().getSettingValue()
        );
    }
}
