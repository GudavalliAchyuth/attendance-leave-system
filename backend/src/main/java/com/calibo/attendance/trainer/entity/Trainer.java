package com.calibo.attendance.trainer.entity;

import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.validation.ValidationUtils;
import com.calibo.attendance.user.entity.User;

import jakarta.persistence.*;

import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.generator.EventType;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "trainers", schema = "public")
public class Trainer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(
            fetch = FetchType.LAZY,
            optional = false
    )
    @JoinColumn(
            name = "user_id",
            nullable = false,
            unique = true,
            updatable = false
    )
    private User user;

    @Column(
            name = "trainer_code",
            nullable = false,
            unique = true,
            length = 50
    )
    private String trainerCode;

    @Column(
            name = "specialization",
            length = 150
    )
    private String specialization;

    @Column(name = "joining_date")
    private LocalDate joiningDate;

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

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Generated(event = EventType.INSERT)
    @Column(
            name = "user_role",
            length = 20,
            insertable = false,
            updatable = false
    )
    private Role userRole = Role.TRAINER;

    protected Trainer() {
    }

    public Trainer(
            User user,
            String trainerCode,
            String specialization,
            LocalDate joiningDate) {

        ValidationUtils.requireNonNull(user, "User");

        ValidationUtils.requireCondition(
                user.getRole() == Role.TRAINER,
                "User must have the TRAINER role"
        );

        this.user = user;
        this.trainerCode = trainerCode;
        this.specialization = specialization;
        this.joiningDate = joiningDate;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getTrainerCode() {
        return trainerCode;
    }

    public void setTrainerCode(String trainerCode) {
        this.trainerCode = trainerCode;
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(
            String specialization) {

        this.specialization = specialization;
    }

    public LocalDate getJoiningDate() {
        return joiningDate;
    }

    public void setJoiningDate(LocalDate joiningDate) {
        this.joiningDate = joiningDate;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Role getUserRole() {
        return userRole;
    }
}