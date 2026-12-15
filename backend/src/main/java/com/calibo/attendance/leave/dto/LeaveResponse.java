package com.calibo.attendance.leave.dto;

import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.common.enums.LeaveType;
import com.calibo.attendance.learner.dto.LearnerSummaryResponse;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record LeaveResponse(

        Long id,

        LearnerSummaryResponse learner,

        LeaveType leaveType,

        LocalDate fromDate,

        LocalDate toDate,

        long calendarDays,

        BigDecimal requestedLeaveDays,

        String reason,

        boolean supportingDocumentAvailable,

        LeaveStatus status,

        LeaveApprovalResponse approval,

        boolean cancellable,

        Instant submittedAt,

        Instant updatedAt,

        Long version

) {
}