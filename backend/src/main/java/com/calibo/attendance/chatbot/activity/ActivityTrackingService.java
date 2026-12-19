package com.calibo.attendance.chatbot.activity;

import com.calibo.attendance.chatbot.repository.ActivityLogRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Objects;

@Service
public class ActivityTrackingService {

    private final ActivityLogRepository activityLogRepository;

    public ActivityTrackingService(
            ActivityLogRepository activityLogRepository
    ) {
        this.activityLogRepository = activityLogRepository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(
            Long actorUserId,
            Long affectedUserId,
            ActivityEventType eventType,
            ActivityModule module,
            String entityType,
            Long entityId,
            String title,
            String description
    ) {
        Objects.requireNonNull(eventType, "Event type is required.");
        Objects.requireNonNull(module, "Module is required.");

        validateId(actorUserId, "Actor user ID");
        validateId(affectedUserId, "Affected user ID");
        validateId(entityId, "Entity ID");

        String safeTitle = validateText(
                title,
                "Activity title",
                200
        );

        String safeDescription = validateText(
                description,
                "Activity description",
                2000
        );

        String safeEntityType = entityType == null
                ? null
                : validateText(entityType, "Entity type", 80);

        activityLogRepository.recordActivity(
                actorUserId,
                affectedUserId,
                eventType.name(),
                module.name(),
                safeEntityType,
                entityId,
                safeTitle,
                safeDescription
        );
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordForUser(
            Long actorUserId,
            Long affectedUserId,
            ActivityEventType eventType,
            ActivityModule module,
            String entityType,
            Long entityId,
            String title,
            String description
    ) {
        Objects.requireNonNull(
                affectedUserId,
                "Affected user ID is required."
        );

        record(
                actorUserId,
                affectedUserId,
                eventType,
                module,
                entityType,
                entityId,
                title,
                description
        );
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordForUsers(
            Long actorUserId,
            Collection<Long> affectedUserIds,
            ActivityEventType eventType,
            ActivityModule module,
            String entityType,
            Long entityId,
            String title,
            String description
    ) {
        Objects.requireNonNull(
                affectedUserIds,
                "Affected users are required."
        );

        affectedUserIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .forEach(userId -> recordForUser(
                        actorUserId,
                        userId,
                        eventType,
                        module,
                        entityType,
                        entityId,
                        title,
                        description
                ));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordSystemActivity(
            Long actorUserId,
            ActivityEventType eventType,
            ActivityModule module,
            String entityType,
            Long entityId,
            String title,
            String description
    ) {
        record(
                actorUserId,
                null,
                eventType,
                module,
                entityType,
                entityId,
                title,
                description
        );
    }

    private String validateText(
            String value,
            String fieldName,
            int maxLength
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " is required."
            );
        }

        String normalized = value.trim();

        if (normalized.length() > maxLength) {
            throw new IllegalArgumentException(
                    fieldName + " cannot exceed "
                            + maxLength + " characters."
            );
        }

        return normalized;
    }

    private void validateId(Long id, String fieldName) {
        if (id != null && id <= 0) {
            throw new IllegalArgumentException(
                    fieldName + " must be positive."
            );
        }
    }
}