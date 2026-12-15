package com.calibo.attendance.notification.dto;

import java.time.Instant;

public record NotificationReadResponse(

        Long notificationId,

        int updatedCount,

        long remainingUnreadCount,

        Instant processedAt,

        String message

) {
}