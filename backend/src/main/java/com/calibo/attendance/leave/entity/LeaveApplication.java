package com.calibo.attendance.leave.entity;

import com.calibo.attendance.common.enums.LeaveType;
import com.calibo.attendance.common.enums.LeaveStatus;
import com.calibo.attendance.common.enums.LeaveDecision;
import com.calibo.attendance.common.validation.ValidationUtils;
import com.calibo.attendance.learner.entity.Learner;

import jakarta.persistence.*;

import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.generator.EventType;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "leave_applications", schema = "public")
public class LeaveApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "learner_id",
            nullable = false,
            updatable = false
    )
    private Learner learner;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(
            name = "leave_type",
            nullable = false,
            length = 20,
            updatable = false
    )
    private LeaveType leaveType;

    @Column(
            name = "from_date",
            nullable = false,
            updatable = false
    )
    private LocalDate fromDate;

    @Column(
            name = "to_date",
            nullable = false,
            updatable = false
    )
    private LocalDate toDate;

    @Column(
            name = "reason",
            nullable = false,
            columnDefinition = "text",
            updatable = false
    )
    private String reason;

    @Column(
            name = "document_key",
            length = 500,
            updatable = false
    )
    private String documentKey;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(
            name = "status",
            nullable = false,
            length = 20
    )
    private LeaveStatus status = LeaveStatus.PENDING;

    @Generated(event = EventType.INSERT)
    @Column(
            name = "submitted_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private Instant submittedAt;

    @Generated(event = {
            EventType.INSERT,
            EventType.UPDATE
    })
    @Column(
            name = "updated_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private Instant updatedAt;

    @Version
    @Column(
            name = "version",
            nullable = false
    )
    private Long version;

    protected LeaveApplication() {
    }

    public LeaveApplication(
            Learner learner,
            LeaveType leaveType,
            LocalDate fromDate,
            LocalDate toDate,
            String reason,
            String documentKey) {

        this.learner = ValidationUtils.requireNonNull(
                learner, "Learner"
        );

        this.leaveType = ValidationUtils.requireNonNull(
                leaveType, "Leave type"
        );

        ValidationUtils.requireDateRange(
                fromDate, toDate
        );

        ValidationUtils.requireCondition(
                leaveType != LeaveType.HALF_DAY
                        || fromDate.equals(toDate),
                "Half-day leave must be for a single date"
        );

        this.fromDate = fromDate;
        this.toDate = toDate;

        this.reason = ValidationUtils.requireNonBlank(
                reason, "Leave reason"
        );

        this.documentKey = ValidationUtils.requireMaxLength(
                documentKey, 500, "Document key"
        );

        this.status = LeaveStatus.PENDING;
    }

    public Long getId() {
        return id;
    }

    public Learner getLearner() {
        return learner;
    }

    public LeaveType getLeaveType() {
        return leaveType;
    }

    public LocalDate getFromDate() {
        return fromDate;
    }

    public LocalDate getToDate() {
        return toDate;
    }

    public String getReason() {
        return reason;
    }

    public String getDocumentKey() {
        return documentKey;
    }

    public LeaveStatus getStatus() {
        return status;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }

    public boolean isPending() {
        return status == LeaveStatus.PENDING;
    }

    public boolean isApproved() {
        return status == LeaveStatus.APPROVED;
    }

    public boolean isHalfDay() {
        return leaveType == LeaveType.HALF_DAY;
    }

    public boolean coversDate(LocalDate date) {

        ValidationUtils.requireNonNull(date, "Date");

        return !date.isBefore(fromDate)
                && !date.isAfter(toDate);
    }

    public void applyDecision(LeaveDecision decision) {

        ValidationUtils.requireNonNull(
                decision, "Leave decision"
        );

        requirePendingStatus();

        this.status = switch (decision) {
            case APPROVED -> LeaveStatus.APPROVED;
            case REJECTED -> LeaveStatus.REJECTED;
        };
    }

    public void cancel() {

        requirePendingStatus();

        this.status = LeaveStatus.CANCELLED;
    }

    private void requirePendingStatus() {

        if (!isPending()) {
            throw new IllegalStateException(
                    "Only pending leave applications "
                            + "can be reviewed or cancelled"
            );
        }
    }
}