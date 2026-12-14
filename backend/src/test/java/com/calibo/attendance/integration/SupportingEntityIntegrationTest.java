package com.calibo.attendance.integration;

import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.common.enums.NotificationType;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.holiday.entity.Holiday;
import com.calibo.attendance.notification.entity.Notification;
import com.calibo.attendance.settings.entity.SystemSetting;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@ActiveProfiles("test")
@Transactional
class SupportingEntityIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    private static final LocalDate START_DATE =
            LocalDate.of(2026, 12, 1);

    private static final LocalDate END_DATE =
            LocalDate.of(2027, 3, 31);

    private static final LocalDate HOLIDAY_DATE =
            LocalDate.of(2026, 12, 25);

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

    // Create fictional notification

    private Notification createNotification(
            User user
    ) {

        return persist(new Notification(
                user,
                "Attendance Updated",
                "Your attendance has been updated.",
                NotificationType.ATTENDANCE
        ));
    }

    // Create temporary system setting

    private SystemSetting createSetting(
            Object value,
            User admin
    ) {

        return persist(new SystemSetting(
                "test." + UUID.randomUUID(),
                value,
                "Integration test setting",
                admin
        ));
    }

    // Verify actual PostgreSQL JSONB type

    private String getJsonType(String settingKey) {

        return (String) entityManager
                .createNativeQuery("""
                        SELECT jsonb_typeof(setting_value)
                        FROM public.system_settings
                        WHERE setting_key = :settingKey
                        """)
                .setParameter(
                        "settingKey",
                        settingKey
                )
                .getSingleResult();
    }

    // IT24 - Global holiday persistence

    @Test
    void shouldPersistGlobalHoliday() {

        User admin = createUser(Role.ADMIN);

        Holiday holiday = persist(new Holiday(
                "Christmas",
                HOLIDAY_DATE,
                null,
                "Academy-wide holiday",
                admin
        ));

        Long holidayId = holiday.getId();

        entityManager.clear();

        Holiday saved = entityManager.find(
                Holiday.class,
                holidayId
        );

        assertNotNull(saved);

        assertEquals(
                "Christmas",
                saved.getHolidayName()
        );

        assertEquals(
                HOLIDAY_DATE,
                saved.getHolidayDate()
        );

        assertEquals(
                "Academy-wide holiday",
                saved.getDescription()
        );

        assertNull(saved.getBatch());
        assertTrue(saved.isGlobalHoliday());

        assertEquals(
                admin.getId(),
                saved.getCreatedBy().getId()
        );

        assertNotNull(saved.getCreatedAt());
    }

    // IT25 - Batch-specific holiday

    @Test
    void shouldPersistBatchSpecificHoliday() {

        User admin = createUser(Role.ADMIN);

        Batch firstBatch = createBatch(admin);
        Batch secondBatch = createBatch(admin);

        Holiday holiday = persist(new Holiday(
                "Batch Holiday",
                HOLIDAY_DATE,
                firstBatch,
                "Holiday for selected batch",
                admin
        ));

        Long holidayId = holiday.getId();

        entityManager.clear();

        Holiday saved = entityManager.find(
                Holiday.class,
                holidayId
        );

        assertNotNull(saved);
        assertFalse(saved.isGlobalHoliday());

        assertEquals(
                firstBatch.getId(),
                saved.getBatch().getId()
        );

        assertTrue(
                saved.appliesToBatch(
                        firstBatch.getId()
                )
        );

        assertFalse(
                saved.appliesToBatch(
                        secondBatch.getId()
                )
        );
    }

    // IT26 - Holiday update

    @Test
    void shouldUpdateHolidayDetails() {

        User admin = createUser(Role.ADMIN);

        Holiday holiday = persist(new Holiday(
                "Original Holiday",
                HOLIDAY_DATE,
                null,
                "Original description",
                admin
        ));

        Long holidayId = holiday.getId();

        holiday.setHolidayName("Updated Holiday");

        holiday.setHolidayDate(
                HOLIDAY_DATE.plusDays(1)
        );

        holiday.setDescription(
                "Updated description"
        );

        entityManager.flush();
        entityManager.clear();

        Holiday saved = entityManager.find(
                Holiday.class,
                holidayId
        );

        assertEquals(
                "Updated Holiday",
                saved.getHolidayName()
        );

        assertEquals(
                HOLIDAY_DATE.plusDays(1),
                saved.getHolidayDate()
        );

        assertEquals(
                "Updated description",
                saved.getDescription()
        );
    }

    // IT27 - Notification persistence

    @Test
    void shouldPersistUnreadNotification() {

        User user = createUser(Role.LEARNER);

        Notification notification =
                createNotification(user);

        Long notificationId =
                notification.getId();

        entityManager.clear();

        Notification saved = entityManager.find(
                Notification.class,
                notificationId
        );

        assertNotNull(saved);

        assertEquals(
                user.getId(),
                saved.getUser().getId()
        );

        assertEquals(
                "Attendance Updated",
                saved.getTitle()
        );

        assertEquals(
                "Your attendance has been updated.",
                saved.getMessage()
        );

        assertEquals(
                NotificationType.ATTENDANCE,
                saved.getType()
        );

        assertFalse(saved.isRead());
        assertNull(saved.getReadAt());
        assertNotNull(saved.getCreatedAt());
    }

    // IT28 - Mark notification as read

    @Test
    void shouldMarkNotificationAsRead() {

        User user = createUser(Role.LEARNER);

        Notification notification =
                createNotification(user);

        Long notificationId =
                notification.getId();

        Instant readTime = notification
                .getCreatedAt()
                .plusSeconds(1);

        notification.markAsRead(readTime);

        entityManager.flush();
        entityManager.clear();

        Notification saved = entityManager.find(
                Notification.class,
                notificationId
        );

        assertTrue(saved.isRead());

        assertEquals(
                readTime,
                saved.getReadAt()
        );
    }

    // IT29 - Mark notification as unread

    @Test
    void shouldMarkNotificationAsUnread() {

        User user = createUser(Role.LEARNER);

        Notification notification =
                createNotification(user);

        Long notificationId =
                notification.getId();

        notification.markAsRead(
                notification.getCreatedAt()
                        .plusSeconds(1)
        );

        entityManager.flush();

        notification.markAsUnread();

        entityManager.flush();
        entityManager.clear();

        Notification saved = entityManager.find(
                Notification.class,
                notificationId
        );

        assertFalse(saved.isRead());
        assertNull(saved.getReadAt());
    }

    // IT30 - JSONB Boolean

    @Test
    void shouldPersistBooleanSetting() {

        User admin = createUser(Role.ADMIN);

        SystemSetting setting =
                createSetting(true, admin);

        String key = setting.getSettingKey();

        entityManager.clear();

        SystemSetting saved = entityManager.find(
                SystemSetting.class,
                key
        );

        assertNotNull(saved);

        assertEquals(
                Boolean.TRUE,
                saved.getSettingValue()
        );

        assertEquals(
                "boolean",
                getJsonType(key)
        );
    }

    // IT31 - JSONB number

    @Test
    void shouldPersistNumericSetting() {

        User admin = createUser(Role.ADMIN);

        SystemSetting setting =
                createSetting(3, admin);

        String key = setting.getSettingKey();

        entityManager.clear();

        SystemSetting saved = entityManager.find(
                SystemSetting.class,
                key
        );

        Number value = assertInstanceOf(
                Number.class,
                saved.getSettingValue()
        );

        assertEquals(3, value.intValue());

        assertEquals(
                "number",
                getJsonType(key)
        );
    }

    // IT32 - JSONB string

    @Test
    void shouldPersistStringSetting() {

        User admin = createUser(Role.ADMIN);

        SystemSetting setting =
                createSetting(
                        "Asia/Kolkata",
                        admin
                );

        String key = setting.getSettingKey();

        entityManager.clear();

        SystemSetting saved = entityManager.find(
                SystemSetting.class,
                key
        );

        assertEquals(
                "Asia/Kolkata",
                saved.getSettingValue()
        );

        assertEquals(
                "string",
                getJsonType(key)
        );
    }

    // IT33 - JSONB array

    @Test
    void shouldPersistArraySetting() {

        User admin = createUser(Role.ADMIN);

        SystemSetting setting = createSetting(
                List.of(1, 2, 3, 4, 5),
                admin
        );

        String key = setting.getSettingKey();

        entityManager.clear();

        SystemSetting saved = entityManager.find(
                SystemSetting.class,
                key
        );

        List<?> values = assertInstanceOf(
                List.class,
                saved.getSettingValue()
        );

        assertEquals(5, values.size());

        for (int i = 0; i < values.size(); i++) {

            Number value = assertInstanceOf(
                    Number.class,
                    values.get(i)
            );

            assertEquals(
                    i + 1,
                    value.intValue()
            );
        }

        assertEquals(
                "array",
                getJsonType(key)
        );
    }

    // IT34 - JSONB object

    @Test
    void shouldPersistObjectSetting() {

        User admin = createUser(Role.ADMIN);

        Map<String, Object> configuration =
                Map.of(
                        "enabled", true,
                        "limit", 3,
                        "channels", List.of(
                                "EMAIL",
                                "IN_APP"
                        )
                );

        SystemSetting setting = createSetting(
                configuration,
                admin
        );

        String key = setting.getSettingKey();

        entityManager.clear();

        SystemSetting saved = entityManager.find(
                SystemSetting.class,
                key
        );

        Map<?, ?> values = assertInstanceOf(
                Map.class,
                saved.getSettingValue()
        );

        assertEquals(
                Boolean.TRUE,
                values.get("enabled")
        );

        Number limit = assertInstanceOf(
                Number.class,
                values.get("limit")
        );

        assertEquals(3, limit.intValue());

        assertEquals(
                List.of("EMAIL", "IN_APP"),
                values.get("channels")
        );

        assertEquals(
                "object",
                getJsonType(key)
        );
    }

    // IT35 - System setting update

    @Test
    void shouldUpdateSystemSetting() {

        User admin = createUser(Role.ADMIN);

        SystemSetting setting =
                createSetting(false, admin);

        String key = setting.getSettingKey();

        setting.updateValue(true, admin);

        setting.updateDescription(
                "Updated integration test setting",
                admin
        );

        entityManager.flush();
        entityManager.clear();

        SystemSetting saved = entityManager.find(
                SystemSetting.class,
                key
        );

        assertEquals(
                Boolean.TRUE,
                saved.getSettingValue()
        );

        assertEquals(
                "Updated integration test setting",
                saved.getDescription()
        );

        assertEquals(
                admin.getId(),
                saved.getUpdatedBy().getId()
        );

        assertNotNull(saved.getUpdatedAt());

        assertEquals(
                "boolean",
                getJsonType(key)
        );
    }
}