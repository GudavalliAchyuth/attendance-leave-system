package com.calibo.attendance.notification.entity;

import com.calibo.attendance.common.enums.NotificationType;
import com.calibo.attendance.common.validation.ValidationUtils;
import com.calibo.attendance.user.entity.User;

import jakarta.persistence.*;

import org.hibernate.annotations.Generated;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.generator.EventType;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "notifications", schema = "public")
public class Notification {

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
            name = "title",
            nullable = false,
            length = 200,
            updatable = false
    )
    private String title;

    @Column(
            name = "message",
            nullable = false,
            columnDefinition = "text",
            updatable = false
    )
    private String message;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(
            name = "type",
            nullable = false,
            length = 30,
            updatable = false
    )
    private NotificationType type;

    @Column(
            name = "is_read",
            nullable = false
    )
    private boolean read = false;

    @Column(name = "read_at")
    private Instant readAt;

    @Generated(event = EventType.INSERT)
    @Column(
            name = "created_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private Instant createdAt;

    protected Notification() {
    }

    public Notification(
            User user,
            String title,
            String message,
            NotificationType type) {

        this.user = ValidationUtils.requireNonNull(
                user, "User"
        );

        ValidationUtils.requireNonBlank(
                title, "Notification title"
        );

        this.title = ValidationUtils.requireMaxLength(
                title, 200, "Notification title"
        );

        this.message = ValidationUtils.requireNonBlank(
                message, "Notification message"
        );

        this.type = ValidationUtils.requireNonNull(
                type, "Notification type"
        );
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public NotificationType getType() {
        return type;
    }

    public boolean isRead() {
        return read;
    }

    public Instant getReadAt() {
        return readAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void markAsRead(Instant timestamp) {

        ValidationUtils.requireNonNull(
                timestamp, "Read timestamp"
        );

        if (read) {
            return;
        }

        if (createdAt != null) {

            ValidationUtils.requireCondition(
                    !timestamp.isBefore(createdAt),
                    "Read timestamp cannot precede "
                            + "notification creation"
            );
        }

        this.read = true;
        this.readAt = timestamp;
    }

    public void markAsUnread() {

        this.read = false;
        this.readAt = null;
    }
}