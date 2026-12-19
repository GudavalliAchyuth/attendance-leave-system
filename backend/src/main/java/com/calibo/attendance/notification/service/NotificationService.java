
package com.calibo.attendance.notification.service;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.common.dto.PageResponse;
import com.calibo.attendance.common.enums.NotificationType;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.common.exception.ResourceNotFoundException;
import com.calibo.attendance.notification.dto.*;
import com.calibo.attendance.notification.entity.Notification;
import com.calibo.attendance.notification.mapper.NotificationMapper;
import com.calibo.attendance.notification.repository.NotificationRepository;
import com.calibo.attendance.settings.service.SystemSettingsReader;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.time.Clock;
import java.time.Instant;

@Service
@Transactional(readOnly = true)
public class NotificationService {

    private final NotificationRepository repository;
    private final NotificationMapper mapper;
    private final UserRepository userRepository;
    private final AuthorizationService authorizationService;
    private final SystemSettingsReader settingsReader;
    private final Clock clock;

    public NotificationService(
            NotificationRepository repository,
            NotificationMapper mapper,
            UserRepository userRepository,
            AuthorizationService authorizationService,
            SystemSettingsReader settingsReader,
            Clock clock) {

        this.repository = repository;
        this.mapper = mapper;
        this.userRepository = userRepository;
        this.authorizationService = authorizationService;
        this.settingsReader = settingsReader;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void sendNotification(
            Long userId,
            String title,
            String message,
            NotificationType type) {

        if (!settingsReader.isNotificationsEnabled()) {
            return;
        }

        User user = userRepository.findById(userId)
                .filter(User::isActive)
                .orElse(null);

        if (user == null) {
            return;
        }

        repository.save(
                new Notification(
                        user,
                        title,
                        message,
                        type));
    }

    public NotificationListResponse getNotifications(
            Boolean read,
            NotificationType type,
            int page,
            int size) {

        authorizationService.requirePermission(
                Permission.NOTIFICATION_READ_OWN);

        Long userId = currentUserId();

        if (page < 0 || size < 1 || size > 100) {

            throw new BadRequestException(
                    "Invalid pagination parameters");
        }

        if (read != null && type != null) {

            throw new BadRequestException(
                    "Use either read or type filtering");
        }

        Pageable pageable = PageRequest.of(page, size);

        Page<Notification> notifications;

        if (read != null) {

            notifications = repository
                    .findByUser_IdAndReadOrderByCreatedAtDescIdDesc(
                            userId, read, pageable);

        } else if (type != null) {

            notifications = repository
                    .findByUser_IdAndTypeOrderByCreatedAtDescIdDesc(
                            userId, type, pageable);

        } else {

            notifications = repository
                    .findByUser_IdOrderByCreatedAtDescIdDesc(
                            userId, pageable);
        }

        return new NotificationListResponse(
                buildSummary(userId),
                PageResponse.from(
                        notifications.map(mapper::toResponse)));
    }

    public NotificationSummaryResponse getSummary() {

        authorizationService.requirePermission(
                Permission.NOTIFICATION_READ_OWN);

        return buildSummary(currentUserId());
    }

    public NotificationResponse getNotification(
            Long notificationId) {

        authorizationService.requirePermission(
                Permission.NOTIFICATION_READ_OWN);

        return repository
                .findByIdAndUser_Id(
                        notificationId,
                        currentUserId())
                .map(mapper::toResponse)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Notification not found"));
    }

    @Transactional
    public NotificationReadResponse markAsRead(
            Long notificationId) {

        authorizationService.requirePermission(
                Permission.NOTIFICATION_UPDATE_OWN);

        Long userId = currentUserId();

        repository.findByIdAndUser_Id(
                        notificationId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Notification not found"));

        Instant now = clock.instant();

        int updated = repository.markAsRead(
                notificationId,
                userId,
                now);

        return new NotificationReadResponse(
                notificationId,
                updated,
                repository.countByUser_IdAndReadFalse(userId),
                now,
                updated == 0
                        ? "Notification already read"
                        : "Notification marked as read");
    }

    @Transactional
    public NotificationReadResponse markAllAsRead() {

        authorizationService.requirePermission(
                Permission.NOTIFICATION_UPDATE_OWN);

        Long userId = currentUserId();

        Instant now = clock.instant();

        int updated = repository.markAllAsRead(
                userId, now);

        return new NotificationReadResponse(
                null,
                updated,
                repository.countByUser_IdAndReadFalse(userId),
                now,
                "Notifications marked as read");
    }

    private NotificationSummaryResponse buildSummary(
            Long userId) {

        long unread =
                repository.countByUser_IdAndReadFalse(userId);

        long total =
                repository.countByUser_Id(userId);

        return mapper.toSummary(total, unread);
    }

    private Long currentUserId() {

        return authorizationService
                .getCurrentUser()
                .userId();
    }
}
