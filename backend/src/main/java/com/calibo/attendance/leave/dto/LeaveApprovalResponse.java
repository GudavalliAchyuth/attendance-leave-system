package com.calibo.attendance.leave.dto;

import com.calibo.attendance.common.enums.LeaveDecision;
import com.calibo.attendance.common.enums.Role;

import java.time.Instant;

public record LeaveApprovalResponse(

        Long id,

        Long leaveApplicationId,

        LeaveDecision decision,

        Long reviewedById,

        String reviewedByName,

        Role reviewerRole,

        String remarks,

        Instant reviewedAt

) {
}