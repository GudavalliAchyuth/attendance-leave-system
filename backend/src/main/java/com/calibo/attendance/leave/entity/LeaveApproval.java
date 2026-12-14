package com.calibo.attendance.leave.entity;

import com.calibo.attendance.common.enums.LeaveDecision;
import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.validation.ValidationUtils;
import com.calibo.attendance.user.entity.User;

import jakarta.persistence.*;

import org.hibernate.annotations.Generated;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.generator.EventType;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Immutable
@Table(name = "leave_approvals", schema = "public")
public class LeaveApproval {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "leave_application_id",
            nullable = false,
            unique = true,
            updatable = false
    )
    private LeaveApplication leaveApplication;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "reviewed_by",
            nullable = false,
            updatable = false
    )
    private User reviewedBy;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(
            name = "decision",
            nullable = false,
            length = 20,
            updatable = false
    )
    private LeaveDecision decision;

    @Column(
            name = "remarks",
            columnDefinition = "text",
            updatable = false
    )
    private String remarks;

    @Generated(event = EventType.INSERT)
    @Column(
            name = "reviewed_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private Instant reviewedAt;

    protected LeaveApproval() {
    }

    public LeaveApproval(
            LeaveApplication leaveApplication,
            User reviewedBy,
            LeaveDecision decision,
            String remarks) {

        this.leaveApplication =
                ValidationUtils.requireNonNull(
                        leaveApplication,
                        "Leave application"
                );

        this.reviewedBy = ValidationUtils.requireNonNull(
                reviewedBy, "Reviewed by"
        );

        this.decision = ValidationUtils.requireNonNull(
                decision, "Leave decision"
        );

        ValidationUtils.requireCondition(
                reviewedBy.getRole() == Role.ADMIN
                        || reviewedBy.getRole() == Role.TRAINER,
                "Reviewer must be an admin or trainer"
        );

        ValidationUtils.requireCondition(
                reviewedBy.isActive(),
                "Reviewer account must be active"
        );

        LeaveStatus expectedStatus = switch (decision) {
            case APPROVED -> LeaveStatus.APPROVED;
            case REJECTED -> LeaveStatus.REJECTED;
        };

        ValidationUtils.requireCondition(
                leaveApplication.getStatus() == expectedStatus,
                "Approval decision must match "
                        + "the leave application status"
        );

        this.remarks = remarks;
    }

    public Long getId() {
        return id;
    }

    public LeaveApplication getLeaveApplication() {
        return leaveApplication;
    }

    public User getReviewedBy() {
        return reviewedBy;
    }

    public LeaveDecision getDecision() {
        return decision;
    }

    public String getRemarks() {
        return remarks;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }
}