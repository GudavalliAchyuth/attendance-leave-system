package com.calibo.attendance.leave.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LeaveSummaryResponse(

        LocalDate fromDate,

        LocalDate toDate,

        long totalApplications,

        long pendingApplications,

        long approvedApplications,

        long rejectedApplications,

        long cancelledApplications,

        long fullDayApplications,

        long halfDayApplications,

        BigDecimal approvedLeaveDays

) {
}