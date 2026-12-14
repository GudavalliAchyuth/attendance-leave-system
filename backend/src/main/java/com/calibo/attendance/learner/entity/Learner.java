package com.calibo.attendance.learner.entity;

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
@Table(name = "learners", schema = "public")
public class Learner {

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
            name = "learner_code",
            nullable = false,
            unique = true,
            length = 50
    )
    private String learnerCode;

    @Column(
            name = "institution",
            length = 200
    )
    private String institution;

    @Column(
            name = "enrollment_date",
            nullable = false
    )
    private LocalDate enrollmentDate;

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
    private Role userRole = Role.LEARNER;

    protected Learner() {
    }

    public Learner(
            User user,
            String learnerCode,
            String institution,
            LocalDate enrollmentDate) {

        ValidationUtils.requireNonNull(user, "User");

        ValidationUtils.requireCondition(
                user.getRole() == Role.LEARNER,
                "User must have the LEARNER role"
        );

        this.user = user;
        this.learnerCode = learnerCode;
        this.institution = institution;
        this.enrollmentDate = enrollmentDate;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getLearnerCode() {
        return learnerCode;
    }

    public void setLearnerCode(String learnerCode) {
        this.learnerCode = learnerCode;
    }

    public String getInstitution() {
        return institution;
    }

    public void setInstitution(String institution) {
        this.institution = institution;
    }

    public LocalDate getEnrollmentDate() {
        return enrollmentDate;
    }

    public void setEnrollmentDate(
            LocalDate enrollmentDate) {

        this.enrollmentDate = enrollmentDate;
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