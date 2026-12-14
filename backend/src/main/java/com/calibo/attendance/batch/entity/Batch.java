package com.calibo.attendance.batch.entity;

import com.calibo.attendance.common.enums.BatchStatus;
import com.calibo.attendance.common.validation.ValidationUtils;
import com.calibo.attendance.user.entity.User;

import jakarta.persistence.*;

import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.generator.EventType;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "batches", schema = "public")
public class Batch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "batch_code",
            nullable = false,
            unique = true,
            length = 50
    )
    private String batchCode;

    @Column(
            name = "batch_name",
            nullable = false,
            length = 150
    )
    private String batchName;

    @Column(
            name = "course_name",
            nullable = false,
            length = 150
    )
    private String courseName;

    @Column(
            name = "start_date",
            nullable = false
    )
    private LocalDate startDate;

    @Column(
            name = "end_date",
            nullable = false
    )
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(
            name = "status",
            nullable = false,
            length = 20
    )
    private BatchStatus status = BatchStatus.ACTIVE;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(
            name = "working_days",
            nullable = false,
            columnDefinition = "smallint[]"
    )
    private Short[] workingDays =
            new Short[]{1, 2, 3, 4, 5};

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "created_by",
            nullable = false,
            updatable = false
    )
    private User createdBy;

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

    protected Batch() {
    }

    public Batch(
            String batchCode,
            String batchName,
            String courseName,
            LocalDate startDate,
            LocalDate endDate,
            Short[] workingDays,
            User createdBy) {

        setBatchCode(batchCode);
        setBatchName(batchName);
        setCourseName(courseName);
        setDateRange(startDate, endDate);
        setWorkingDays(workingDays);

        this.createdBy = ValidationUtils.requireNonNull(
                createdBy, "Created by"
        );

        this.status = BatchStatus.ACTIVE;
    }

    public Long getId() {
        return id;
    }

    public String getBatchCode() {
        return batchCode;
    }

    public void setBatchCode(String batchCode) {

        ValidationUtils.requireNonBlank(
                batchCode, "Batch code"
        );

        this.batchCode = ValidationUtils.requireMaxLength(
                batchCode, 50, "Batch code"
        );
    }

    public String getBatchName() {
        return batchName;
    }

    public void setBatchName(String batchName) {

        ValidationUtils.requireNonBlank(
                batchName, "Batch name"
        );

        this.batchName = ValidationUtils.requireMaxLength(
                batchName, 150, "Batch name"
        );
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {

        ValidationUtils.requireNonBlank(
                courseName, "Course name"
        );

        this.courseName = ValidationUtils.requireMaxLength(
                courseName, 150, "Course name"
        );
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setDateRange(
            LocalDate startDate,
            LocalDate endDate) {

        ValidationUtils.requireDateRange(
                startDate, endDate
        );

        this.startDate = startDate;
        this.endDate = endDate;
    }

    public BatchStatus getStatus() {
        return status;
    }

    public void setStatus(BatchStatus status) {

        this.status = ValidationUtils.requireNonNull(
                status, "Batch status"
        );
    }

    public Short[] getWorkingDays() {
        return workingDays.clone();
    }

    public void setWorkingDays(Short[] workingDays) {

        ValidationUtils.requireNonNull(
                workingDays, "Working days"
        );

        ValidationUtils.requireCondition(
                workingDays.length >= 1
                        && workingDays.length <= 7,
                "Working days must contain 1 to 7 days"
        );

        Set<Short> uniqueDays = new HashSet<>();

        for (Short day : workingDays) {

            ValidationUtils.requireCondition(
                    day != null && day >= 1 && day <= 7,
                    "Working day must be between 1 and 7"
            );

            ValidationUtils.requireCondition(
                    uniqueDays.add(day),
                    "Duplicate working days are not allowed"
            );
        }

        this.workingDays = workingDays.clone();
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}