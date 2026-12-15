package com.calibo.attendance.notification.mapper;

import com.calibo.attendance.notification.dto.NotificationResponse;
import com.calibo.attendance.notification.dto.NotificationSummaryResponse;
import com.calibo.attendance.notification.entity.Notification;

import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class NotificationMapper {

    public NotificationResponse toResponse(
            Notification notification
    ) {

        Objects.requireNonNull(
                notification,
                "Notification is required"
        );

        return new NotificationResponse(
                notification.getId(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getType(),
                notification.isRead(),
                notification.getReadAt(),
                notification.getCreatedAt()
        );
    }

    public NotificationSummaryResponse toSummary(
            long totalNotifications,
            long unreadNotifications
    ) {

        if (totalNotifications < 0
                || unreadNotifications < 0
                || unreadNotifications > totalNotifications) {

            throw new IllegalArgumentException(
                    "Invalid notification counts"
            );
        }

        return new NotificationSummaryResponse(
                totalNotifications,
                unreadNotifications,
                totalNotifications - unreadNotifications,
                unreadNotifications > 0
        );
    }
}