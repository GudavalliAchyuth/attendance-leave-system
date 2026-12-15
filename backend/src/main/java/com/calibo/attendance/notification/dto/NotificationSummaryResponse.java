package com.calibo.attendance.notification.dto;

public record NotificationSummaryResponse(

        long totalNotifications,

        long unreadNotifications,

        long readNotifications,

        boolean hasUnreadNotifications

) {
}