package com.calibo.attendance.auth.entity;

import com.calibo.attendance.common.validation.ValidationUtils;
import com.calibo.attendance.user.entity.User;

import jakarta.persistence.*;

import org.hibernate.annotations.Generated;
import org.hibernate.generator.EventType;

import java.time.Instant;

@Entity
@Table(
        name = "password_reset_tokens",
        schema = "public"
)
public class PasswordResetToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "user_id",
            nullable = false,
            updatable = false
    )
    private User user;

    @Column(
            name = "token_hash",
            nullable = false,
            unique = true,
            length = 255,
            updatable = false
    )
    private String tokenHash;

    @Column(
            name = "expires_at",
            nullable = false,
            updatable = false
    )
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Generated(event = EventType.INSERT)
    @Column(
            name = "created_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private Instant createdAt;

    protected PasswordResetToken() {
    }

    public PasswordResetToken(
            User user,
            String tokenHash,
            Instant expiresAt,
            Instant issuedAt) {

        this.user = ValidationUtils.requireNonNull(
                user, "User"
        );

        ValidationUtils.requireNonBlank(
                tokenHash, "Token hash"
        );

        this.tokenHash = ValidationUtils.requireMaxLength(
                tokenHash, 255, "Token hash"
        );

        this.expiresAt = ValidationUtils.requireNonNull(
                expiresAt, "Expiration timestamp"
        );

        ValidationUtils.requireNonNull(
                issuedAt, "Issued timestamp"
        );

        ValidationUtils.requireCondition(
                expiresAt.isAfter(issuedAt),
                "Token expiration must be after issuance"
        );
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getUsedAt() {
        return usedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isUsed() {
        return usedAt != null;
    }

    public boolean isExpired(Instant timestamp) {

        ValidationUtils.requireNonNull(
                timestamp, "Timestamp"
        );

        return !timestamp.isBefore(expiresAt);
    }

    public boolean isUsable(Instant timestamp) {

        ValidationUtils.requireNonNull(
                timestamp, "Timestamp"
        );

        return !isUsed()
                && !isExpired(timestamp)
                && user.isActive()
                && (createdAt == null
                || !timestamp.isBefore(createdAt));
    }

    public void markAsUsed(Instant timestamp) {

        ValidationUtils.requireNonNull(
                timestamp, "Usage timestamp"
        );

        if (!isUsable(timestamp)) {
            throw new IllegalStateException(
                    "Password reset token is not usable"
            );
        }

        this.usedAt = timestamp;
    }
}