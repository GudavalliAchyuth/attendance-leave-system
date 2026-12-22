
package com.calibo.attendance.attendance.service;

import com.calibo.attendance.attendance.dto.AttendanceSummaryResponse;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;

@Service
public class DashboardSummaryService {

    private final AttendanceCalculationService calculationService;

    public DashboardSummaryService(
            AttendanceCalculationService calculationService) {

        this.calculationService = calculationService;
    }

    public AttendanceSummaryResponse combine(
            LocalDate fromDate,
            LocalDate toDate,
            Collection<AttendanceSummaryResponse> summaries) {

        long workingDays = 0;
        long holidayDays = 0;
        long nonWorkingDays = 0;

        long presentDays = 0;
        long absentDays = 0;
        long lateDays = 0;
        long pendingDays = 0;

        long fullDayLeaveDays = 0;
        long halfDayLeaveDays = 0;

        BigDecimal approvedLeaveDays = BigDecimal.ZERO;
        BigDecimal eligibleAttendanceDays = BigDecimal.ZERO;
        BigDecimal attendedDays = BigDecimal.ZERO;
        BigDecimal absentEquivalentDays = BigDecimal.ZERO;
        BigDecimal pendingEquivalentDays = BigDecimal.ZERO;

        for (AttendanceSummaryResponse summary : summaries) {

            workingDays += summary.workingDays();
            holidayDays += summary.holidayDays();
            nonWorkingDays += summary.nonWorkingDays();

            presentDays += summary.presentDays();
            absentDays += summary.absentDays();
            lateDays += summary.lateDays();
            pendingDays += summary.pendingDays();

            fullDayLeaveDays += summary.fullDayLeaveDays();
            halfDayLeaveDays += summary.halfDayLeaveDays();

            approvedLeaveDays = approvedLeaveDays.add(
                    summary.approvedLeaveDays());

            eligibleAttendanceDays = eligibleAttendanceDays.add(
                    summary.eligibleAttendanceDays());

            attendedDays = attendedDays.add(
                    summary.attendedDays());

            absentEquivalentDays = absentEquivalentDays.add(
                    summary.absentEquivalentDays());

            pendingEquivalentDays = pendingEquivalentDays.add(
                    summary.pendingEquivalentDays());
        }

        BigDecimal attendancePercentage =
                calculationService.calculatePercentage(
                        attendedDays,
                        eligibleAttendanceDays);

        return new AttendanceSummaryResponse(
                fromDate,
                toDate,
                workingDays,
                holidayDays,
                nonWorkingDays,
                presentDays,
                absentDays,
                lateDays,
                pendingDays,
                fullDayLeaveDays,
                halfDayLeaveDays,
                approvedLeaveDays,
                eligibleAttendanceDays,
                attendedDays,
                absentEquivalentDays,
                pendingEquivalentDays,
                attendancePercentage,
                pendingDays == 0);
    }
    public BigDecimal averageLearnerAttendance(
        Collection<AttendanceSummaryResponse> summaries) {

    return averagePercentages(
            summaries.stream()
                    .map(AttendanceSummaryResponse::attendancePercentage)
                    .toList());
}

public BigDecimal averagePercentages(
        Collection<BigDecimal> percentages) {

    return calculationService.calculateAverageAttendance(
            percentages);
}

public BigDecimal calculatePercentage(
        BigDecimal attendedDays,
        BigDecimal eligibleDays) {

    return calculationService.calculatePercentage(
            attendedDays, eligibleDays);
}
}
