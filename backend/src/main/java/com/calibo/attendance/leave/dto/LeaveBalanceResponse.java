package com.calibo.attendance.leave.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LeaveBalanceResponse(

        Long learnerId,

        LocalDate fromDate,

        LocalDate toDate,

        BigDecimal approvedFullDayLeave,

        BigDecimal approvedHalfDayLeave,

        BigDecimal totalApprovedLeave,

        BigDecimal totalPendingLeave,

        long approvedApplications,

        long pendingApplications

) {
}