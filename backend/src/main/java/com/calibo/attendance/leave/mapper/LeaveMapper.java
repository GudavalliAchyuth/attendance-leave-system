package com.calibo.attendance.leave.mapper;

import com.calibo.attendance.leave.dto.LeaveApprovalResponse;
import com.calibo.attendance.leave.dto.LeaveResponse;
import com.calibo.attendance.leave.entity.LeaveApplication;
import com.calibo.attendance.leave.entity.LeaveApproval;
import com.calibo.attendance.learner.mapper.LearnerMapper;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

@Component
public class LeaveMapper {

    private final LearnerMapper learnerMapper;

    public LeaveMapper(LearnerMapper learnerMapper) {

        this.learnerMapper = learnerMapper;
    }

    public LeaveResponse toResponse(
            LeaveApplication application,
            LeaveApproval approval,
            BigDecimal requestedLeaveDays,
            boolean cancellable
    ) {

        Objects.requireNonNull(
                application,
                "Leave application is required"
        );

        Objects.requireNonNull(
                requestedLeaveDays,
                "Requested leave days are required"
        );

        long calendarDays = ChronoUnit.DAYS.between(
                application.getFromDate(),
                application.getToDate()
        ) + 1;

        boolean supportingDocumentAvailable =
                application.getDocumentKey() != null
                        && !application.getDocumentKey().isBlank();

        return new LeaveResponse(
                application.getId(),

                learnerMapper.toSummary(
                        application.getLearner()
                ),

                application.getLeaveType(),
                application.getFromDate(),
                application.getToDate(),
                calendarDays,
                requestedLeaveDays,
                application.getReason(),
                supportingDocumentAvailable,
                application.getStatus(),

                approval == null
                        ? null
                        : toApprovalResponse(approval),

                cancellable && application.isPending(),
                application.getSubmittedAt(),
                application.getUpdatedAt(),
                application.getVersion()
        );
    }

    public LeaveApprovalResponse toApprovalResponse(
            LeaveApproval approval
    ) {

        Objects.requireNonNull(
                approval,
                "Leave approval is required"
        );

        return new LeaveApprovalResponse(
                approval.getId(),
                approval.getLeaveApplication().getId(),
                approval.getDecision(),
                approval.getReviewedBy().getId(),
                approval.getReviewedBy().getFullName(),
                approval.getReviewedBy().getRole(),
                approval.getRemarks(),
                approval.getReviewedAt()
        );
    }
}