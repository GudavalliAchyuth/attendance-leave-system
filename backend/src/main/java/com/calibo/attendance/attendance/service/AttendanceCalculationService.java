
package com.calibo.attendance.attendance.service;

import com.calibo.attendance.common.enums.AttendanceStatus;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;
import com.calibo.attendance.settings.service.SystemSettingsReader;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collection;

@Service
public class AttendanceCalculationService {

    private final SystemSettingsReader settings;

    // Standalone calculator for the original BRD examples and pure unit tests.
    public AttendanceCalculationService() {
        this.settings = null;
    }

    @Autowired
    public AttendanceCalculationService(SystemSettingsReader settings) {
        this.settings = settings;
    }

    private static final BigDecimal ZERO =
            BigDecimal.ZERO;

    private static final BigDecimal ONE =
            BigDecimal.ONE;

    private static final BigDecimal HALF =
            new BigDecimal("0.5");

    private static final BigDecimal HUNDRED =
            new BigDecimal("100");

    public record DayAttendance(
            AttendanceStatus status,
            BigDecimal leaveFraction) {
    }

    public record CalculationResult(
            long totalWorkingDays,
            long presentCount,
            long absentCount,
            long lateCount,
            long fullDayLeaveCount,
            long halfDayLeaveCount,
            long pendingCount,
            BigDecimal attendedDays,
            BigDecimal absentDays,
            BigDecimal approvedLeaveDays,
            BigDecimal pendingDays,
            BigDecimal countableWorkingDays,
            BigDecimal attendancePercentage) {
    }

    public CalculationResult calculate(
            Collection<DayAttendance> workingDays) {
        return calculate(workingDays, settings == null
                ? AttendanceCalculationPolicy.BRD_DEFAULT : settings.getAttendanceCalculationPolicy());
    }

    public CalculationResult calculate(Collection<DayAttendance> workingDays,
            AttendanceCalculationPolicy policy) {
        java.util.Objects.requireNonNull(policy, "Attendance calculation policy");

        long totalWorkingDays = 0;
        long presentCount = 0;
        long absentCount = 0;
        long lateCount = 0;
        long fullDayLeaveCount = 0;
        long halfDayLeaveCount = 0;
        long pendingCount = 0;

        BigDecimal attendedDays = ZERO;
        BigDecimal absentDays = ZERO;
        BigDecimal approvedLeaveDays = ZERO;
        BigDecimal pendingDays = ZERO;
        BigDecimal countableDays = ZERO;

        for (DayAttendance day : workingDays) {

            if (day == null) {
                throw new IllegalArgumentException(
                        "Working day cannot be null");
            }

            totalWorkingDays++;

            AttendanceStatus status =
                    day.status() == null
                            ? AttendanceStatus.PENDING
                            : day.status();

            BigDecimal leaveFraction =
                    day.leaveFraction() == null
                            ? ZERO
                            : day.leaveFraction();

            validateLeaveFraction(leaveFraction);

            approvedLeaveDays =
                    approvedLeaveDays.add(leaveFraction);

            // Count only the approved portion; the remaining half still follows its mark.
            switch (policy.approvedLeaveTreatment()) {
                case EXCLUDED -> { }
                case COUNT_AS_ABSENT -> {
                    countableDays = countableDays.add(leaveFraction);
                    absentDays = absentDays.add(leaveFraction);
                }
                case COUNT_AS_PRESENT -> {
                    countableDays = countableDays.add(leaveFraction);
                    attendedDays = attendedDays.add(leaveFraction);
                }
            }

            if (leaveFraction.compareTo(ONE) == 0) {

                fullDayLeaveCount++;
                continue;
            }

            if (leaveFraction.compareTo(HALF) == 0) {
                halfDayLeaveCount++;
            }

            BigDecimal availableFraction =
                    ONE.subtract(leaveFraction);

            switch (status) {

                case PRESENT -> {

                    presentCount++;

                    attendedDays = attendedDays.add(
                            availableFraction);

                    countableDays = countableDays.add(
                            availableFraction);
                }

                case LATE -> {

                    lateCount++;
                    BigDecimal credit = policy.lateCredit(availableFraction);
                    attendedDays = attendedDays.add(credit);
                    if (credit.compareTo(availableFraction) < 0) {
                        absentDays = absentDays.add(availableFraction.subtract(credit));
                    }
                    countableDays = countableDays.add(availableFraction);
                }

                case ABSENT -> {

                    absentCount++;
                    if (policy.countAbsence()) {
                        absentDays = absentDays.add(availableFraction);
                        countableDays = countableDays.add(availableFraction);
                    }
                }

                case PENDING -> {

                    pendingCount++;

                    pendingDays = pendingDays.add(
                            availableFraction);
                }

                case ON_LEAVE -> {

                    throw new IllegalArgumentException(
                            "ON_LEAVE requires full-day leave");
                }
            }
        }

        return new CalculationResult(
                totalWorkingDays,
                presentCount,
                absentCount,
                lateCount,
                fullDayLeaveCount,
                halfDayLeaveCount,
                pendingCount,
                attendedDays,
                absentDays,
                approvedLeaveDays,
                pendingDays,
                countableDays,
                calculatePercentage(
                        attendedDays, countableDays));
    }

    public BigDecimal calculatePercentage(
            BigDecimal attendedDays,
            BigDecimal countableDays) {

        if (attendedDays == null
                || countableDays == null
                || attendedDays.signum() < 0
                || countableDays.signum() < 0
                || attendedDays.compareTo(countableDays) > 0) {

            throw new IllegalArgumentException(
                    "Invalid attendance totals");
        }

        if (countableDays.signum() == 0) {

            // No resolved countable attendance.
            return null;
        }

        return attendedDays
                .multiply(HUNDRED)
                .divide(
                        countableDays,
                        2,
                        RoundingMode.HALF_UP);
    }

    public BigDecimal calculateAverageAttendance(
        Collection<BigDecimal> percentages) {

    BigDecimal total = BigDecimal.ZERO;
    long count = 0;

    for (BigDecimal percentage : percentages) {

        if (percentage == null) {
            continue;
        }

        if (percentage.signum() < 0
                || percentage.compareTo(HUNDRED) > 0) {

            throw new IllegalArgumentException(
                    "Invalid attendance percentage");
        }

        total = total.add(percentage);
        count++;
    }

    if (count == 0) {
        return null;
    }

    return total.divide(
            BigDecimal.valueOf(count),
            2,
            RoundingMode.HALF_UP);
}
    private void validateLeaveFraction(
            BigDecimal leaveFraction) {

        if (leaveFraction.compareTo(ZERO) != 0
                && leaveFraction.compareTo(HALF) != 0
                && leaveFraction.compareTo(ONE) != 0) {

            throw new IllegalArgumentException(
                    "Invalid approved leave fraction");
        }
    }
}
