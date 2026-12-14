package com.calibo.attendance.assignment.entity;

import com.calibo.attendance.batch.entity.Batch;
import com.calibo.attendance.trainer.entity.Trainer;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.common.validation.ValidationUtils;

import jakarta.persistence.*;

import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "trainer_batches", schema = "public")
public class TrainerBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "trainer_id",
            nullable = false,
            updatable = false
    )
    private Trainer trainer;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "batch_id",
            nullable = false,
            updatable = false
    )
    private Batch batch;

    @Column(
            name = "assigned_from",
            nullable = false,
            updatable = false
    )
    private LocalDate assignedFrom;

    @Column(name = "assigned_to")
    private LocalDate assignedTo;

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "assigned_by",
            nullable = false,
            updatable = false
    )
    private User assignedBy;

    @Generated(event = EventType.INSERT)
    @Column(
            name = "created_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private Instant createdAt;

    protected TrainerBatch() {
    }

    public TrainerBatch(
            Trainer trainer,
            Batch batch,
            LocalDate assignedFrom,
            LocalDate assignedTo,
            User assignedBy) {

        this.trainer = ValidationUtils.requireNonNull(
                trainer, "Trainer"
        );

        this.batch = ValidationUtils.requireNonNull(
                batch, "Batch"
        );

        this.assignedFrom = ValidationUtils.requireNonNull(
                assignedFrom, "Assignment start date"
        );

        this.assignedBy = ValidationUtils.requireNonNull(
                assignedBy, "Assigned by"
        );

        setAssignedTo(assignedTo);
    }

    public Long getId() {
        return id;
    }

    public Trainer getTrainer() {
        return trainer;
    }

    public Batch getBatch() {
        return batch;
    }

    public LocalDate getAssignedFrom() {
        return assignedFrom;
    }

    public LocalDate getAssignedTo() {
        return assignedTo;
    }

    public void setAssignedTo(LocalDate assignedTo) {

        if (assignedTo != null) {
            ValidationUtils.requireDateRange(
                    assignedFrom, assignedTo
            );
        }

        this.assignedTo = assignedTo;
    }

    public User getAssignedBy() {
        return assignedBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isOpenEnded() {
        return assignedTo == null;
    }

    public boolean isAssignedOn(LocalDate date) {

        ValidationUtils.requireNonNull(date, "Date");

        return !date.isBefore(assignedFrom)
                && (assignedTo == null
                || !date.isAfter(assignedTo));
    }
}