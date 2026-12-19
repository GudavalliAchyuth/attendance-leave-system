package com.calibo.attendance.auth.entity;

import com.calibo.attendance.common.validation.ValidationUtils;
import com.calibo.attendance.user.entity.User;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Entity
@Table(
        name = "refresh_tokens",
        schema = "public"
)
public class RefreshToken {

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

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;

    protected RefreshToken() {
    }

    public RefreshToken(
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

        // Use the issuance clock for creation and expiry. Avoid rounding creation into the future.
        this.createdAt = issuedAt.truncatedTo(ChronoUnit.MICROS);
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

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public boolean isRevoked() {
        return revokedAt != null;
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

        return !isRevoked()
                && !isExpired(timestamp)
                && user.isActive()
                && (createdAt == null
                || !timestamp.isBefore(createdAt));
    }

    public void revoke(Instant timestamp) {

        ValidationUtils.requireNonNull(
                timestamp, "Revocation timestamp"
        );

        if (isRevoked()) {
            return;
        }

        if (createdAt != null) {

            ValidationUtils.requireCondition(
                    !timestamp.isBefore(createdAt),
                    "Revocation cannot precede creation"
            );
        }

        this.revokedAt = timestamp;
    }
}