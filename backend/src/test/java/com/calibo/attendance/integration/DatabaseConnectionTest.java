package com.calibo.attendance.integration;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@ActiveProfiles("test")
@Transactional
class DatabaseConnectionTest {

    @Autowired
    private EntityManager entityManager;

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
    void shouldHaveAllFifteenMappedEntities() {

        int entityCount = entityManager
                .getMetamodel()
                .getEntities()
                .size();

        assertEquals(15, entityCount);
    }

    @Test
    void shouldHaveAllSevenSuccessfulMigrations() {

        Number migrationCount = (Number) entityManager
                .createNativeQuery("""
                        SELECT COUNT(*)
                        FROM public.flyway_schema_history
                        WHERE success = true
                          AND version IS NOT NULL
                        """)
                .getSingleResult();

        assertEquals(7L, migrationCount.longValue());
    }

    @Test
    void shouldHaveSevenDefaultSystemSettings() {

        Number settingsCount = (Number) entityManager
                .createNativeQuery("""
                        SELECT COUNT(*)
                        FROM public.system_settings
                        """)
                .getSingleResult();

        assertEquals(7L, settingsCount.longValue());
    }
}