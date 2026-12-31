package com.calibo.attendance.attendance.service;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

final class DailyAttendanceEmail {
    private DailyAttendanceEmail() {}

    static String status(AttendanceCalculationService.DayAttendance day) {
        String mark = switch (day.status()) {
            case PRESENT -> "Present";
            case ABSENT -> "Absent";
            case LATE -> "Late";
            case ON_LEAVE -> "Approved leave";
            case PENDING -> "Pending (not yet resolved)";
        };
        return day.leaveFraction().signum() > 0 && day.leaveFraction().compareTo(java.math.BigDecimal.ONE) < 0
                ? "Approved half-day leave. Remaining half: " + mark : mark;
    }

    static String message(LocalDate day, Map<String, String> batches, AttendanceSummaryResponse summary) {
        String today = batches.entrySet().stream().map(e -> e.getKey() + " — " + e.getValue())
                .collect(Collectors.joining("\n"));
        var percentage = summary.attendancePercentage();
        String rate = percentage == null ? "Not available yet (no resolved attendance)"
                : percentage.toPlainString() + "%";
        String note = summary.pendingDays() == 0 ? "" : "\nPending marks are excluded. Your percentage may change.";
        return "Attendance for " + day.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH))
                + "\n" + today + "\n\nMonth-to-date attendance: " + rate + note;
    }
}
