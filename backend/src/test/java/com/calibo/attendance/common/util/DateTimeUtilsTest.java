package com.calibo.attendance.common.util;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DateTimeUtilsTest {

    private static final ZoneId BUSINESS_ZONE =
            ZoneId.of("Asia/Kolkata");

    private static final Set<Integer> WORKING_DAYS =
            Set.of(1, 2, 3, 4, 5);

    private static final Instant FIXED_INSTANT =
            Instant.parse("2026-12-14T18:45:00Z");

    private static final Clock FIXED_CLOCK =
            Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC);

    @Test
    void shouldReturnCurrentTimestamp() {

        assertEquals(
                FIXED_INSTANT,
                DateTimeUtils.currentTimestamp(FIXED_CLOCK)
        );
    }

    @Test
    void shouldRejectNullClockForTimestamp() {

        assertThrows(
                IllegalArgumentException.class,
                () -> DateTimeUtils.currentTimestamp(null)
        );
    }

    @Test
    void shouldReturnCurrentUtcDate() {

        assertEquals(
                LocalDate.of(2026, 12, 14),
                DateTimeUtils.currentDate(
                        FIXED_CLOCK, ZoneOffset.UTC
                )
        );
    }

    @Test
    void shouldReturnCorrectBusinessDate() {

        assertEquals(
                LocalDate.of(2026, 12, 15),
                DateTimeUtils.currentDate(
                        FIXED_CLOCK, BUSINESS_ZONE
                )
        );
    }

    @Test
    void shouldRejectNullClockForCurrentDate() {

        assertThrows(
                IllegalArgumentException.class,
                () -> DateTimeUtils.currentDate(
                        null, BUSINESS_ZONE
                )
        );
    }

    @Test
    void shouldRejectNullTimezone() {

        assertThrows(
                IllegalArgumentException.class,
                () -> DateTimeUtils.currentDate(
                        FIXED_CLOCK, null
                )
        );
    }

    @Test
    void shouldReturnStartOfMonth() {

        assertEquals(
                LocalDate.of(2026, 12, 1),
                DateTimeUtils.startOfMonth(
                        YearMonth.of(2026, 12)
                )
        );
    }

    @Test
    void shouldReturnEndOfMonth() {

        assertEquals(
                LocalDate.of(2026, 12, 31),
                DateTimeUtils.endOfMonth(
                        YearMonth.of(2026, 12)
                )
        );
    }

    @Test
    void shouldHandleLeapYearFebruary() {

        assertEquals(
                LocalDate.of(2028, 2, 29),
                DateTimeUtils.endOfMonth(
                        YearMonth.of(2028, 2)
                )
        );
    }

    @Test
    void shouldHandleNonLeapYearFebruary() {

        assertEquals(
                LocalDate.of(2027, 2, 28),
                DateTimeUtils.endOfMonth(
                        YearMonth.of(2027, 2)
                )
        );
    }

    @Test
    void shouldRejectNullMonthForStartDate() {

        assertThrows(
                IllegalArgumentException.class,
                () -> DateTimeUtils.startOfMonth(null)
        );
    }

    @Test
    void shouldRejectNullMonthForEndDate() {

        assertThrows(
                IllegalArgumentException.class,
                () -> DateTimeUtils.endOfMonth(null)
        );
    }

    @Test
    void shouldCalculateInclusiveDateDuration() {

        assertEquals(
                3L,
                DateTimeUtils.daysBetweenInclusive(
                        LocalDate.of(2026, 12, 14),
                        LocalDate.of(2026, 12, 16)
                )
        );
    }

    @Test
    void shouldCalculateSingleDayDuration() {

        LocalDate date = LocalDate.of(2026, 12, 14);

        assertEquals(
                1L,
                DateTimeUtils.daysBetweenInclusive(
                        date, date
                )
        );
    }

    @Test
    void shouldCalculateDurationAcrossYears() {

        assertEquals(
                3L,
                DateTimeUtils.daysBetweenInclusive(
                        LocalDate.of(2026, 12, 31),
                        LocalDate.of(2027, 1, 2)
                )
        );
    }

    @Test
    void shouldRejectReversedDateRange() {

        assertThrows(
                IllegalArgumentException.class,
                () -> DateTimeUtils.daysBetweenInclusive(
                        LocalDate.of(2026, 12, 16),
                        LocalDate.of(2026, 12, 14)
                )
        );
    }

    @Test
    void shouldIdentifyDateWithinRange() {

        assertTrue(
                DateTimeUtils.isWithinDateRange(
                        LocalDate.of(2026, 12, 15),
                        LocalDate.of(2026, 12, 14),
                        LocalDate.of(2026, 12, 16)
                )
        );
    }

    @Test
    void shouldIncludeStartDateInRange() {

        LocalDate start = LocalDate.of(2026, 12, 14);
        LocalDate end = LocalDate.of(2026, 12, 16);

        assertTrue(
                DateTimeUtils.isWithinDateRange(
                        start, start, end
                )
        );
    }

    @Test
    void shouldIncludeEndDateInRange() {

        LocalDate start = LocalDate.of(2026, 12, 14);
        LocalDate end = LocalDate.of(2026, 12, 16);

        assertTrue(
                DateTimeUtils.isWithinDateRange(
                        end, start, end
                )
        );
    }

    @Test
    void shouldRejectDateOutsideRange() {

        assertFalse(
                DateTimeUtils.isWithinDateRange(
                        LocalDate.of(2026, 12, 17),
                        LocalDate.of(2026, 12, 14),
                        LocalDate.of(2026, 12, 16)
                )
        );
    }

    @Test
    void shouldRejectNullDateForRangeCheck() {

        assertThrows(
                IllegalArgumentException.class,
                () -> DateTimeUtils.isWithinDateRange(
                        null,
                        LocalDate.of(2026, 12, 14),
                        LocalDate.of(2026, 12, 16)
                )
        );
    }

    @Test
    void shouldIdentifyMondayAsWorkingDay() {

        assertTrue(
                DateTimeUtils.isWorkingDay(
                        LocalDate.of(2026, 12, 14),
                        WORKING_DAYS
                )
        );
    }

    @Test
    void shouldIdentifySundayAsNonWorkingDay() {

        assertFalse(
                DateTimeUtils.isWorkingDay(
                        LocalDate.of(2026, 12, 20),
                        WORKING_DAYS
                )
        );
    }

    @Test
    void shouldSupportCustomWorkingDays() {

        assertTrue(
                DateTimeUtils.isWorkingDay(
                        LocalDate.of(2026, 12, 19),
                        Set.of(1, 2, 3, 4, 5, 6)
                )
        );
    }

    @Test
    void shouldRejectEmptyWorkingDays() {

        assertThrows(
                IllegalArgumentException.class,
                () -> DateTimeUtils.isWorkingDay(
                        LocalDate.of(2026, 12, 14),
                        Set.of()
                )
        );
    }

    @Test
    void shouldRejectInvalidWorkingDayNumber() {

        assertThrows(
                IllegalArgumentException.class,
                () -> DateTimeUtils.isWorkingDay(
                        LocalDate.of(2026, 12, 14),
                        Set.of(1, 2, 8)
                )
        );
    }

    @Test
    void shouldRejectNullWorkingDayValue() {

        Set<Integer> days = new HashSet<>();

        days.add(1);
        days.add(null);

        assertThrows(
                IllegalArgumentException.class,
                () -> DateTimeUtils.isWorkingDay(
                        LocalDate.of(2026, 12, 14),
                        days
                )
        );
    }

    @Test
    void shouldRejectNullWorkingDays() {

        assertThrows(
                IllegalArgumentException.class,
                () -> DateTimeUtils.isWorkingDay(
                        LocalDate.of(2026, 12, 14),
                        null
                )
        );
    }

    @Test
    void shouldGenerateInclusiveDateList() {

        List<LocalDate> dates =
                DateTimeUtils.datesBetweenInclusive(
                        LocalDate.of(2026, 12, 14),
                        LocalDate.of(2026, 12, 16)
                );

        assertEquals(
                List.of(
                        LocalDate.of(2026, 12, 14),
                        LocalDate.of(2026, 12, 15),
                        LocalDate.of(2026, 12, 16)
                ),
                dates
        );
    }

    @Test
    void shouldGenerateSingleDateList() {

        LocalDate date = LocalDate.of(2026, 12, 14);

        assertEquals(
                List.of(date),
                DateTimeUtils.datesBetweenInclusive(
                        date, date
                )
        );
    }

    @Test
    void shouldRejectReversedRangeForDateList() {

        assertThrows(
                IllegalArgumentException.class,
                () -> DateTimeUtils.datesBetweenInclusive(
                        LocalDate.of(2026, 12, 16),
                        LocalDate.of(2026, 12, 14)
                )
        );
    }

    @Test
    void shouldPreventDateListModification() {

        List<LocalDate> dates =
                DateTimeUtils.datesBetweenInclusive(
                        LocalDate.of(2026, 12, 14),
                        LocalDate.of(2026, 12, 16)
                );

        assertThrows(
                UnsupportedOperationException.class,
                () -> dates.add(
                        LocalDate.of(2026, 12, 17)
                )
        );
    }
}