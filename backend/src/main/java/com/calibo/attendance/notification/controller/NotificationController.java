
package com.calibo.attendance.notification.controller;

import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.common.enums.NotificationType;
import com.calibo.attendance.notification.dto.*;
import com.calibo.attendance.notification.service.NotificationService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
@PreAuthorize("isAuthenticated()")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(
            NotificationService notificationService) {

        this.notificationService = notificationService;
    }

    @GetMapping
    public ApiResponse<NotificationListResponse> getNotifications(

            @RequestParam(required = false)
            Boolean read,

            @RequestParam(required = false)
            NotificationType type,

            @RequestParam(defaultValue = "0")
            int page,

            @RequestParam(defaultValue = "20")
            int size) {

        return ApiResponse.success(
                "Notifications retrieved successfully",
                notificationService.getNotifications(
                        read, type, page, size));
    }

    @GetMapping("/summary")
    public ApiResponse<NotificationSummaryResponse> getSummary() {

        return ApiResponse.success(
                "Notification summary retrieved successfully",
                notificationService.getSummary());
    }

    @GetMapping("/{notificationId}")
    public ApiResponse<NotificationResponse> getNotification(
            @PathVariable Long notificationId) {

        return ApiResponse.success(
                "Notification retrieved successfully",
                notificationService.getNotification(
                        notificationId));
    }

    @PatchMapping("/{notificationId}/read")
    public ApiResponse<NotificationReadResponse> markAsRead(
            @PathVariable Long notificationId) {

        return ApiResponse.success(
                "Notification processed successfully",
                notificationService.markAsRead(
                        notificationId));
    }

    @PatchMapping("/read-all")
    public ApiResponse<NotificationReadResponse> markAllAsRead() {

        return ApiResponse.success(
                "Notifications processed successfully",
                notificationService.markAllAsRead());
    }
}
