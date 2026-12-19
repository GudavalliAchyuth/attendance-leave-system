package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.settings.service.SystemSettingsReader;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChatbotLeaveQueryServiceTest {

    private ChatbotLeaveQueryService service;

    private static final LocalDate TODAY =
            LocalDate.of(2026, 12, 16);

    @BeforeEach
    void setUp() {

        SystemSettingsReader settingsReader =
                mock(SystemSettingsReader.class);

        when(settingsReader.today())
                .thenReturn(TODAY);

        service = new ChatbotLeaveQueryService(
                settingsReader
        );
    }

    // =========================================
    // Single date formats
    // =========================================

    @ParameterizedTest
    @CsvSource({
        "Leave on 2026-12-15, 2026-12-15, false",
        "Leave on 15/12/2026, 2026-12-15, false",
        "Leave on 15 December 2026, 2026-12-15, false",
        "Leave on 15th December 2026, 2026-12-15, false",
        "Leave on 15 Dec 2026, 2026-12-15, false",
        "Leave on 15 December, 2026-12-15, true",
        "Leave on 15/12, 2026-12-15, true",
        "Leave today, 2026-12-16, false",
        "Leave tomorrow, 2026-12-17, false",
        "Leave yesterday, 2026-12-15, false"
    })
    void shouldParseSingleDates(
            String question,
            String expectedDate,
            boolean inferredYear
    ) {

        var result = service.parse(question);

        LocalDate date =
                LocalDate.parse(expectedDate);

        assertAll(
                () -> assertEquals(
                        date,
                        result.fromDate()
                ),

                () -> assertEquals(
                        date,
                        result.toDate()
                ),

                () -> assertEquals(
                        inferredYear,
                        result.inferredYear()
                ),

                () -> assertTrue(
                        result.hasDateFilter()
                ),

                () -> assertTrue(
                        result.hasFilters()
                )
        );
    }

    // =========================================
    // Calendar periods
    // =========================================

    @ParameterizedTest
    @CsvSource({
        "Leave this week, 2026-12-14, 2026-12-20",
        "Leave next week, 2026-12-21, 2026-12-27",
        "Leave last week, 2026-12-07, 2026-12-13",
        "Leave this month, 2026-12-01, 2026-12-31",
        "Leave next month, 2027-01-01, 2027-01-31",
        "Leave last month, 2026-11-01, 2026-11-30"
    })
    void shouldParseCalendarPeriods(
            String question,
            String expectedFromDate,
            String expectedToDate
    ) {

        var result = service.parse(question);

        assertEquals(
                LocalDate.parse(expectedFromDate),
                result.fromDate()
        );

        assertEquals(
                LocalDate.parse(expectedToDate),
                result.toDate()
        );

        assertTrue(result.hasDateFilter());

        assertFalse(result.inferredYear());
    }

    // =========================================
    // Leave status filters
    // =========================================

    @ParameterizedTest
    @CsvSource({
        "Show my approved leave applications, APPROVED",
        "List my pending leave applications, PENDING",
        "Show my rejected leave applications, REJECTED",
        "Show my cancelled leave applications, CANCELLED",
        "Show my canceled leave applications, CANCELLED"
    })
    void shouldParseStatusFilters(
            String question,
            LeaveStatus expectedStatus
    ) {

        var result = service.parse(question);

        assertEquals(
                expectedStatus,
                result.status()
        );

        assertTrue(result.hasFilters());

        assertFalse(result.hasDateFilter());
    }

    // =========================================
    // Status questions must not filter records
    // =========================================

    @Test
    void shouldNotFilterStatusQuestions() {

        var result = service.parse(
                "Was my leave approved?"
        );

        assertNull(result.status());

        assertFalse(result.hasFilters());
    }

    // =========================================
    // Combined date and status filter
    // =========================================

    @Test
    void shouldCombineDateAndStatusFilters() {

        var result = service.parse(
                "Show approved leave on 15 December 2026"
        );

        assertEquals(
                LeaveStatus.APPROVED,
                result.status()
        );

        assertEquals(
                LocalDate.of(2026, 12, 15),
                result.fromDate()
        );

        assertEquals(
                LocalDate.of(2026, 12, 15),
                result.toDate()
        );

        assertTrue(result.hasFilters());
    }

    // =========================================
    // Invalid and unsupported queries
    // =========================================

    @ParameterizedTest
    @ValueSource(strings = {
        "Leave on 31 February 2026",
        "Leave on 2026-13-15",
        "Leave today and tomorrow",
        "Leave on 15/12/2026 and 16/12/2026",
        "Show approved and rejected leave",
        "Show leave excluding approved applications",
        "Was my leave approved on 15 December 2026?"
    })
    void shouldRejectInvalidQueries(String question) {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.parse(question)
        );
    }
}