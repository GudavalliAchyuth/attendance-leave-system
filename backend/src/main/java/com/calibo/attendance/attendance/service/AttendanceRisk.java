package com.calibo.attendance.attendance.service;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;

public record AttendanceRisk(String level, BigDecimal rate, BigDecimal afterAbsence,
                             int recoveryDays, boolean provisional, int target) {
    public AttendanceRisk(String level, BigDecimal rate, BigDecimal afterAbsence,
            int recoveryDays, boolean provisional) {
        this(level, rate, afterAbsence, recoveryDays, provisional, 75);
    }

    public static AttendanceRisk of(AttendanceSummaryResponse summary) {
        return of(summary, 75);
    }

    public static AttendanceRisk of(AttendanceSummaryResponse summary, int target) {
        return of(summary, target, true);
    }

    public static AttendanceRisk of(AttendanceSummaryResponse summary, int target, boolean countAbsence) {
        if (target < 1 || target > 99) throw new IllegalArgumentException("Invalid attendance target");
        BigDecimal attended = summary.attendedDays();
        BigDecimal total = summary.eligibleAttendanceDays();
        if (total.signum() == 0) return null;
        // Work from unrounded day totals. One full attendance closes 100 - target units.
        BigDecimal goal = BigDecimal.valueOf(target);
        BigDecimal gap = total.multiply(goal).subtract(attended.multiply(BigDecimal.valueOf(100)));
        BigDecimal absence = countAbsence ? BigDecimal.ONE : BigDecimal.ZERO;
        if (gap.add(goal.multiply(absence)).signum() <= 0) return null;
        BigDecimal next = attended.multiply(BigDecimal.valueOf(100))
                .divide(total.add(absence), 2, RoundingMode.HALF_UP);
        return new AttendanceRisk(gap.signum() > 0 ? "LOW" : "AT_RISK",
                summary.attendancePercentage(), next,
                gap.max(BigDecimal.ZERO).divide(BigDecimal.valueOf(100 - target), 0,
                        RoundingMode.CEILING).intValueExact(),
                !summary.calculationComplete(), target);
    }

    public String message() {
        String advice = recoveryDays > 0
                ? "Below " + target + "%. To reach " + target + "% with no further absences, attend " + recoveryDays
                    + " more full " + (recoveryDays == 1 ? "day." : "days.")
                : "One more full absence would bring you to " + afterAbsence + "%, below " + target + "%.";
        return "This month so far: " + rate + "%. " + advice
                + (provisional ? " Pending days excluded." : "");
    }
}
