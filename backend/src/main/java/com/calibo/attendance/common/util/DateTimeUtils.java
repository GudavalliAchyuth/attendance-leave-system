package com.calibo.attendance.common.util;

import com.calibo.attendance.common.validation.ValidationUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

public final class DateTimeUtils {

    private DateTimeUtils() {
    }

    public static Instant currentTimestamp(Clock clock) {

        ValidationUtils.requireNonNull(clock, "Clock");

        return clock.instant();
    }

    public static LocalDate currentDate(
            Clock clock,
            ZoneId zoneId) {

        ValidationUtils.requireNonNull(clock, "Clock");
        ValidationUtils.requireNonNull(zoneId, "Timezone");

        return LocalDate.now(clock.withZone(zoneId));
    }

    public static LocalDate startOfMonth(YearMonth month) {

        ValidationUtils.requireNonNull(month, "Month");

        return month.atDay(1);
    }

    public static LocalDate endOfMonth(YearMonth month) {

        ValidationUtils.requireNonNull(month, "Month");

        return month.atEndOfMonth();
    }

    public static long daysBetweenInclusive(
            LocalDate startDate,
            LocalDate endDate) {

        ValidationUtils.requireDateRange(
                startDate, endDate
        );

        return ChronoUnit.DAYS.between(
                startDate, endDate
        ) + 1;
    }

    public static boolean isWithinDateRange(
            LocalDate date,
            LocalDate startDate,
            LocalDate endDate) {

        ValidationUtils.requireNonNull(date, "Date");

        ValidationUtils.requireDateRange(
                startDate, endDate
        );

        return !date.isBefore(startDate)
                && !date.isAfter(endDate);
    }

    public static boolean isWorkingDay(
            LocalDate date,
            Set<Integer> workingDays) {

        ValidationUtils.requireNonNull(date, "Date");

        ValidationUtils.requireNonNull(
                workingDays, "Working days"
        );

        if (workingDays.isEmpty() ||
                workingDays.stream().anyMatch(
                        day -> day == null
                                || day < 1
                                || day > 7
                )) {

            throw new IllegalArgumentException(
                    "Working days must contain values from 1 to 7"
            );
        }

        return workingDays.contains(
                date.getDayOfWeek().getValue()
        );
    }

    public static List<LocalDate> datesBetweenInclusive(
            LocalDate startDate,
            LocalDate endDate) {

        long totalDays = daysBetweenInclusive(
                startDate, endDate
        );

        return startDate.datesUntil(endDate)
                .limit(totalDays - 1)
                .collect(java.util.stream.Collectors.collectingAndThen(
                        java.util.stream.Collectors.toCollection(
                                java.util.ArrayList::new
                        ),
                        dates -> {
                            dates.add(endDate);
                            return List.copyOf(dates);
                        }
                ));
    }
}