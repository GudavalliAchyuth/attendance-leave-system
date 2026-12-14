package com.calibo.attendance.holiday.entity;

import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.common.validation.ValidationUtils;

import jakarta.persistence.*;

import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

@Entity
@Table(name = "holidays", schema = "public")
public class Holiday {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "holiday_name",
            nullable = false,
            length = 150
    )
    private String holidayName;

    @Column(
            name = "holiday_date",
            nullable = false
    )
    private LocalDate holidayDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id")
    private Batch batch;

    @Column(
            name = "description",
            columnDefinition = "text"
    )
    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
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

    protected Holiday() {
    }

    public Holiday(
            String holidayName,
            LocalDate holidayDate,
            Batch batch,
            String description,
            User createdBy) {

        setHolidayName(holidayName);
        setHolidayDate(holidayDate);

        this.batch = batch;
        this.description = description;

        this.createdBy = ValidationUtils.requireNonNull(
                createdBy, "Created by"
        );
    }

    public Long getId() {
        return id;
    }

    public String getHolidayName() {
        return holidayName;
    }

    public void setHolidayName(String holidayName) {

        ValidationUtils.requireNonBlank(
                holidayName, "Holiday name"
        );

        this.holidayName = ValidationUtils.requireMaxLength(
                holidayName, 150, "Holiday name"
        );
    }

    public LocalDate getHolidayDate() {
        return holidayDate;
    }

    public void setHolidayDate(LocalDate holidayDate) {

        this.holidayDate = ValidationUtils.requireNonNull(
                holidayDate, "Holiday date"
        );
    }

    public Batch getBatch() {
        return batch;
    }

    public void setBatch(Batch batch) {
        this.batch = batch;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isGlobalHoliday() {
        return batch == null;
    }

    public boolean appliesToBatch(Long batchId) {

        ValidationUtils.requirePositiveId(
                batchId, "Batch ID"
        );

        return isGlobalHoliday()
                || Objects.equals(batch.getId(), batchId);
    }
}