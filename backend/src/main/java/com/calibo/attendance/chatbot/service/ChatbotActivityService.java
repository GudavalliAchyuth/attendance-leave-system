package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.chatbot.repository.ActivityLogRepository;
import com.calibo.attendance.chatbot.repository.PlatformUpdateRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class ChatbotActivityService {

    private final AuthorizationService authorizationService;
    private final ActivityLogRepository activityRepository;
    private final PlatformUpdateRepository updateRepository;

    public ChatbotActivityService(
            AuthorizationService authorizationService,
            ActivityLogRepository activityRepository,
            PlatformUpdateRepository updateRepository
    ) {
        this.authorizationService = authorizationService;
        this.activityRepository = activityRepository;
        this.updateRepository = updateRepository;
    }

    public Map<String, Object> getMyRecentChanges(int days) {

        var user = authorizationService.getCurrentUser();

        Instant since = calculateSince(days);

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("scope", "OWN_ACCOUNT");
        result.put("since", since);

        result.put(
                "activities",
                activityRepository.findUserActivities(
                        user.userId(), since, 50
                )
        );

        result.put(
                "activitySummary",
                activityRepository.summarizeUserActivities(
                        user.userId(), since
                )
        );

        result.put(
                "platformUpdates",
                updateRepository.findUpdatesSince(
                        user.role().name(), since, 20
                )
        );

        result.put(
                "coverageNote",
                "Only recorded activity events are included. "
                + "Historical changes may not be available."
        );

        return result;
    }

    public Map<String, Object> getAcademyRecentChanges(
            int days
    ) {
        authorizationService.requireAdmin();

        Instant since = calculateSince(days);

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("scope", "ACADEMY");
        result.put("since", since);

        result.put(
                "activities",
                activityRepository.findAcademyActivities(
                        since, 50
                )
        );

        result.put(
                "activitySummary",
                activityRepository.summarizeAcademyActivities(
                        since
                )
        );

        result.put(
                "coverageNote",
                "Counts represent recorded activity entries, "
                + "not necessarily unique business operations."
        );

        return result;
    }

    public Map<String, Object> getLatestPlatformUpdates() {

        var user = authorizationService.getCurrentUser();

        return Map.of(
                "updates",
                updateRepository.findLatestUpdates(
                        user.role().name(), 20
                )
        );
    }

    public Map<String, Object> getModuleUpdates(
            String moduleName
    ) {
        var user = authorizationService.getCurrentUser();

        return Map.of(
                "module", moduleName,
                "updates",
                updateRepository.findModuleUpdates(
                        user.role().name(),
                        moduleName,
                        20
                )
        );
    }

    private Instant calculateSince(int days) {

        if (days < 1 || days > 90) {
            throw new IllegalArgumentException(
                    "Activity period must be between "
                    + "1 and 90 days."
            );
        }

        return Instant.now().minus(
                days, ChronoUnit.DAYS
        );
    }
}