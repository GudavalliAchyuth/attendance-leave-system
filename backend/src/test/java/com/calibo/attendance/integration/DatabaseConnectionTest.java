package com.calibo.attendance.integration;

import jakarta.persistence.EntityManager;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@ActiveProfiles("test")
@Transactional
class DatabaseConnectionTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private Flyway flyway;

    @Test
    void shouldConnectToTestDatabase() {

        String databaseName = (String) entityManager
                .createNativeQuery("SELECT current_database()")
                .getSingleResult();

        assertEquals(
                "attendance_test_db",
                databaseName,
                "Integration tests must use the test database"
        );
    }

    @Test
    void shouldUseExpectedDatabaseUser() {

        String databaseUser = (String) entityManager
                .createNativeQuery("SELECT current_user")
                .getSingleResult();

        assertEquals("attendance_app", databaseUser);
    }

    @Test
    void shouldHaveAllSixteenMappedEntitiesIncludingLeaveDocument() {

        int entityCount = entityManager
                .getMetamodel()
                .getEntities()
                .size();

        assertEquals(16, entityCount);
        assertNotNull(entityManager.getMetamodel().entity(
                com.calibo.attendance.leave.entity.LeaveDocument.class));
    }

    @Test
    void shouldHaveAllVersionedMigrationsSuccessfullyApplied() {

        assertTrue(
                flyway.validateWithResult().validationSuccessful,
                "All Flyway migrations must pass validation"
        );

        assertEquals(
                0,
                flyway.info().pending().length,
                "No migrations should remain pending"
        );

        Set<String> expectedVersions = Arrays.stream(
                        flyway.info().all()
                )
                .filter(migration -> migration.getVersion() != null)
                .map(migration -> migration.getVersion().getVersion())
                .collect(Collectors.toSet());

        List<?> migrationRows = entityManager
                .createNativeQuery("""
                        SELECT version
                        FROM public.flyway_schema_history
                        WHERE success = true
                          AND version IS NOT NULL
                        """)
                .getResultList();

        Set<String> appliedVersions = new HashSet<>();

        for (Object version : migrationRows) {
            appliedVersions.add(version.toString());
        }

        assertFalse(
                expectedVersions.isEmpty(),
                "Versioned migrations must exist"
        );

        assertEquals(
                expectedVersions,
                appliedVersions,
                "All versioned migrations must be successfully applied"
        );

        Number failedMigrations = (Number) entityManager
                .createNativeQuery("""
                        SELECT COUNT(*)
                        FROM public.flyway_schema_history
                        WHERE success = false
                        """)
                .getSingleResult();

        assertEquals(
                0L,
                failedMigrations.longValue(),
                "No failed migrations should exist"
        );
    }

    @Test
    void shouldHaveEightDefaultSystemSettings() {

        Number settingsCount = (Number) entityManager
                .createNativeQuery("""
                        SELECT COUNT(*)
                        FROM public.system_settings
                        """)
                .getSingleResult();

        assertEquals(8L, settingsCount.longValue());

        assertEquals("75", entityManager.createNativeQuery("""
                SELECT CAST(setting_value AS text)
                FROM public.system_settings
                WHERE setting_key = 'attendance.warning_target_percent'
                """).getSingleResult());
    }
}
