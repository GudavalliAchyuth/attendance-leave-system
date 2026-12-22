package com.calibo.attendance.attendance.service;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;

public record AttendanceRisk(String level, BigDecimal rate, BigDecimal afterAbsence,
                             int recoveryDays, boolean provisional) {
    public static AttendanceRisk of(AttendanceSummaryResponse summary) {
        BigDecimal attended = summary.attendedDays();
        BigDecimal total = summary.eligibleAttendanceDays();
        if (total.signum() == 0) return null;
        // At 75%, each attended day closes one unit of the 3*total - 4*attended gap.
        BigDecimal gap = total.multiply(BigDecimal.valueOf(3))
                .subtract(attended.multiply(BigDecimal.valueOf(4)));
        if (gap.compareTo(BigDecimal.valueOf(-3)) <= 0) return null;
        BigDecimal next = attended.multiply(BigDecimal.valueOf(100))
                .divide(total.add(BigDecimal.ONE), 2, RoundingMode.HALF_UP);
        return new AttendanceRisk(gap.signum() > 0 ? "LOW" : "AT_RISK",
                summary.attendancePercentage(), next,
                gap.max(BigDecimal.ZERO).setScale(0, RoundingMode.CEILING).intValueExact(),
                !summary.calculationComplete());
    }

    public String message() {
        String advice = recoveryDays > 0
                ? "Below 75%. To reach 75% with no further absences, attend " + recoveryDays
                    + " more full " + (recoveryDays == 1 ? "day." : "days.")
                : "One more full absence would bring you to " + afterAbsence + "%, below 75%.";
        return "This month so far: " + rate + "%. " + advice
                + (provisional ? " Pending days excluded." : "");
    }
}
