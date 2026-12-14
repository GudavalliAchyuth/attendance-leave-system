package com.calibo.attendance.attendance.entity;

import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.leave.entity.LeaveApplication;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.common.enums.AttendanceStatus;
import com.calibo.attendance.common.validation.ValidationUtils;

import jakarta.persistence.*;

import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.generator.EventType;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

@Entity
@Table(name = "attendance", schema = "public")
public class Attendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "learner_id",
            nullable = false,
            updatable = false
    )
    private Learner learner;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "batch_id",
            nullable = false,
            updatable = false
    )
    private Batch batch;

    @Column(
            name = "attendance_date",
            nullable = false,
            updatable = false
    )
    private LocalDate attendanceDate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(
            name = "status",
            nullable = false,
            length = 20
    )
    private AttendanceStatus status =
            AttendanceStatus.PENDING;

    @Column(
            name = "leave_fraction",
            nullable = false,
            precision = 2,
            scale = 1
    )
    private BigDecimal leaveFraction =
            new BigDecimal("0.0");

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "leave_application_id")
    private LeaveApplication leaveApplication;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "marked_by")
    private User markedBy;

    @Column(
            name = "remarks",
            columnDefinition = "text"
    )
    private String remarks;

    @Generated(event = EventType.INSERT)
    @Column(
            name = "created_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private Instant createdAt;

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
    @Column(name = "version", nullable = false)
    private Long version;

    protected Attendance() {
    }

    public Attendance(
            Learner learner,
            Batch batch,
            LocalDate attendanceDate) {

        this.learner = ValidationUtils.requireNonNull(
                learner, "Learner"
        );

        this.batch = ValidationUtils.requireNonNull(
                batch, "Batch"
        );

        this.attendanceDate =
                ValidationUtils.requireNonNull(
                        attendanceDate, "Attendance date"
                );
    }

    public Long getId() {
        return id;
    }

    public Learner getLearner() {
        return learner;
    }

    public Batch getBatch() {
        return batch;
    }

    public LocalDate getAttendanceDate() {
        return attendanceDate;
    }

    public AttendanceStatus getStatus() {
        return status;
    }

    public BigDecimal getLeaveFraction() {
        return leaveFraction;
    }

    public LeaveApplication getLeaveApplication() {
        return leaveApplication;
    }

    public User getMarkedBy() {
        return markedBy;
    }

    public String getRemarks() {
        return remarks;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }

    public boolean hasApprovedLeave() {
        return leaveFraction.compareTo(
                BigDecimal.ZERO
        ) > 0;
    }

    public boolean isFullDayLeave() {
        return leaveFraction.compareTo(
                BigDecimal.ONE
        ) == 0;
    }

    public boolean isHalfDayLeave() {
        return leaveFraction.compareTo(
                new BigDecimal("0.5")
        ) == 0;
    }

    public boolean isPending() {
        return status == AttendanceStatus.PENDING;
    }

    public void markAttendance(
            AttendanceStatus status,
            User markedBy,
            String remarks) {

        ValidationUtils.requireNonNull(
                status, "Attendance status"
        );

        ValidationUtils.requireNonNull(
                markedBy, "Marked by"
        );

        ValidationUtils.requireCondition(
                status == AttendanceStatus.PRESENT
                        || status == AttendanceStatus.ABSENT
                        || status == AttendanceStatus.LATE,
                "Manual attendance must be "
                        + "PRESENT, ABSENT or LATE"
        );

        if (isFullDayLeave()) {
            throw new IllegalStateException(
                    "Approved full-day leave "
                            + "cannot be overwritten"
            );
        }

        this.status = status;
        this.markedBy = markedBy;
        this.remarks = remarks;
    }

    public void applyApprovedLeave(
            LeaveApplication leaveApplication,
            User processedBy) {

        ValidationUtils.requireNonNull(
                leaveApplication, "Leave application"
        );

        ValidationUtils.requireNonNull(
                processedBy, "Processed by"
        );

        ValidationUtils.requireCondition(
                leaveApplication.isApproved(),
                "Leave application must be approved"
        );

        ValidationUtils.requireCondition(
                learner.getId() != null
                        && Objects.equals(
                                learner.getId(),
                                leaveApplication
                                        .getLearner()
                                        .getId()
                        ),
                "Leave must belong to the same learner"
        );

        ValidationUtils.requireCondition(
                leaveApplication.coversDate(attendanceDate),
                "Leave must cover the attendance date"
        );

        if (this.leaveApplication != null
                && !Objects.equals(
                        this.leaveApplication.getId(),
                        leaveApplication.getId()
                )) {

            throw new IllegalStateException(
                    "Attendance already has approved leave"
            );
        }

        if (leaveApplication.isHalfDay()) {

            if (isFullDayLeave()) {
                throw new IllegalStateException(
                        "Full-day leave cannot be replaced"
                );
            }

            this.leaveFraction =
                    new BigDecimal("0.5");

        } else {

            this.leaveFraction =
                    new BigDecimal("1.0");

            this.status = AttendanceStatus.ON_LEAVE;
        }

        this.leaveApplication = leaveApplication;
        this.markedBy = processedBy;
    }
}