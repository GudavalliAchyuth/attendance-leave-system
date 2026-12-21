package com.calibo.attendance.user.entity;

import com.calibo.attendance.common.enums.Role;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.generator.EventType;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "users", schema = "public")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "username",
            nullable = false,
            length = 100
    )
    private String username;

    @Column(
            name = "email",
            nullable = false,
            length = 255
    )
    private String email;

    @Column(
            name = "password_hash",
            nullable = false,
            length = 255
    )
    private String passwordHash;

    @Column(
            name = "full_name",
            nullable = false,
            length = 150
    )
    private String fullName;

    @Column(
            name = "phone",
            length = 20
    )
    private String phone;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(
            name = "role",
            nullable = false,
            length = 20
    )
    private Role role;

    @Column(
            name = "is_active",
            nullable = false
    )
    private boolean active = true;

    // A null expiry identifies a normal account, including all pre-V15 users.
    @Column(name = "initial_password_expires_at")
    private Instant initialPasswordExpiresAt;

    @Column(name = "activation_code_hash", length = 255)
    private String activationCodeHash;

    public boolean requiresInitialChange() { return initialPasswordExpiresAt != null; }

    public boolean requiresActivationCode() { return activationCodeHash != null; }

    public boolean initialPasswordValidAt(Instant now) {
        return requiresInitialChange() && now.isBefore(initialPasswordExpiresAt);
    }

    public String activationDigest() { return activationCodeHash; }

    public void beginInitialSetup(Instant expiry, String digest) {
        if (role == Role.ADMIN || lastLoginAt != null) {
            throw new IllegalStateException("Only unused non-admin accounts can be enrolled.");
        }
        initialPasswordExpiresAt = java.util.Objects.requireNonNull(expiry);
        activationCodeHash = digest;
    }

    public void finishInitialSetup(String encodedPassword) {
        setPasswordHash(encodedPassword);
        activationCodeHash = null;
        initialPasswordExpiresAt = null;
    }

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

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

    protected User() {
    }

    public User(
            String username,
            String email,
            String passwordHash,
            String fullName,
            String phone,
            Role role) {

        this.username = username;
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.phone = phone;
        this.role = role;
        this.active = true;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Role getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Instant getLastLoginAt() {
        return lastLoginAt;
    }

    public void setLastLoginAt(Instant lastLoginAt) {
        this.lastLoginAt = lastLoginAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}