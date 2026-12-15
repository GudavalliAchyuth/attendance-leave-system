package com.calibo.attendance.leave.dto;

import com.calibo.attendance.common.enums.LeaveDecision;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record LeaveDecisionRequest(

        @NotNull(message = "Leave decision is required")
        LeaveDecision decision,

        @Size(
                max = 1000,
                message = "Remarks cannot exceed 1000 characters"
        )
        String remarks,

        @NotNull(message = "Record version is required")
        @PositiveOrZero(message = "Invalid record version")
        Long version

) {

    @AssertTrue(
            message = "Rejection reason is required"
    )
    public boolean isRejectionReasonValid() {

        return decision != LeaveDecision.REJECTED
                || (remarks != null && !remarks.isBlank());
    }
}