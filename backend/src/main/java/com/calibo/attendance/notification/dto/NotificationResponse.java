package com.calibo.attendance.notification.dto;

import com.calibo.attendance.common.enums.NotificationType;

import java.time.Instant;

public record NotificationResponse(

        Long id,

        String title,

        String message,

        NotificationType type,

        boolean read,

        Instant readAt,

        Instant createdAt

) {
}