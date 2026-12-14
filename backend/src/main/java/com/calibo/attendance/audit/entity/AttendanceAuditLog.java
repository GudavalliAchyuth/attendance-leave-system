package com.calibo.attendance.audit.entity;

import com.calibo.attendance.attendance.entity.Attendance;
import com.calibo.attendance.common.enums.AttendanceStatus;
import com.calibo.attendance.common.validation.ValidationUtils;
import com.calibo.attendance.user.entity.User;

import jakarta.persistence.*;

import org.hibernate.annotations.Generated;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.generator.EventType;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Collections;

@Entity
@Immutable
@Table(
        name = "attendance_audit_logs",
        schema = "public"
)
public class AttendanceAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "attendance_id",
            nullable = false,
            updatable = false
    )
    private Attendance attendance;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(
            name = "old_status",
            length = 20,
            updatable = false
    )
    private AttendanceStatus oldStatus;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(
            name = "new_status",
            nullable = false,
            length = 20,
            updatable = false
    )
    private AttendanceStatus newStatus;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(
            name = "old_values",
            columnDefinition = "jsonb",
            updatable = false
    )
    private Map<String, Object> oldValues;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(
            name = "new_values",
            nullable = false,
            columnDefinition = "jsonb",
            updatable = false
    )
    private Map<String, Object> newValues;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "changed_by",
            nullable = false,
            updatable = false
    )
    private User changedBy;

    @Column(
            name = "change_reason",
            nullable = false,
            columnDefinition = "text",
            updatable = false
    )
    private String changeReason;

    @Generated(event = EventType.INSERT)
    @Column(
            name = "changed_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private Instant changedAt;

    protected AttendanceAuditLog() {
    }

    public AttendanceAuditLog(
            Attendance attendance,
            AttendanceStatus oldStatus,
            Map<String, Object> oldValues,
            User changedBy,
            String changeReason) {

        this.attendance = ValidationUtils.requireNonNull(
                attendance, "Attendance"
        );

        this.oldStatus = oldStatus;
        this.newStatus = attendance.getStatus();

        this.oldValues = copyValues(oldValues);
        this.newValues = snapshot(attendance);

        this.changedBy = ValidationUtils.requireNonNull(
                changedBy, "Changed by"
        );

        this.changeReason =
                ValidationUtils.requireNonBlank(
                        changeReason, "Change reason"
                );
    }

    public Long getId() {
        return id;
    }

    public Attendance getAttendance() {
        return attendance;
    }

    public AttendanceStatus getOldStatus() {
        return oldStatus;
    }

    public AttendanceStatus getNewStatus() {
        return newStatus;
    }

    public Map<String, Object> getOldValues() {
        return copyValues(oldValues);
    }

    public Map<String, Object> getNewValues() {
        return copyValues(newValues);
    }

    public User getChangedBy() {
        return changedBy;
    }

    public String getChangeReason() {
        return changeReason;
    }

    public Instant getChangedAt() {
        return changedAt;
    }

    public static Map<String, Object> snapshot(
            Attendance attendance) {

        ValidationUtils.requireNonNull(
                attendance, "Attendance"
        );

        Map<String, Object> values =
                new LinkedHashMap<>();

        values.put(
                "learnerId",
                attendance.getLearner().getId()
        );

        values.put(
                "batchId",
                attendance.getBatch().getId()
        );

        values.put(
                "attendanceDate",
                attendance.getAttendanceDate().toString()
        );

        values.put(
                "status",
                attendance.getStatus().name()
        );

        values.put(
                "leaveFraction",
                attendance.getLeaveFraction()
        );

        values.put(
                "leaveApplicationId",
                attendance.getLeaveApplication() == null
                        ? null
                        : attendance.getLeaveApplication().getId()
        );

        values.put(
                "markedBy",
                attendance.getMarkedBy() == null
                        ? null
                        : attendance.getMarkedBy().getId()
        );

        values.put(
                "remarks",
                attendance.getRemarks()
        );

        return Collections.unmodifiableMap(values);
    }

    private static Map<String, Object> copyValues(
            Map<String, Object> values) {

        if (values == null) {
            return null;
        }

        return Collections.unmodifiableMap(
                new LinkedHashMap<>(values)
        );
    }
}