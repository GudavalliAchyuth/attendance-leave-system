package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.common.enums.Role;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class ChatbotAccountContextService {

    private final AuthorizationService authorizationService;

    public ChatbotAccountContextService(
            AuthorizationService authorizationService
    ) {
        this.authorizationService = authorizationService;
    }

    public Long getCurrentUserId() {
        return authorizationService
                .getCurrentUser()
                .userId();
    }

    public Role getCurrentRole() {
        return authorizationService
                .getCurrentUser()
                .role();
    }

    public Map<String, Object> getAccountContext() {

        var user = authorizationService.getCurrentUser();

        Map<String, Object> context = new LinkedHashMap<>();

        context.put("role", user.role().name());
        context.put("generatedAt", Instant.now());

        switch (user.role()) {

            case ADMIN -> {
                context.put("scope", "ACADEMY");
                context.put(
                        "description",
                        "Administrator with authorized "
                        + "academy management access."
                );
            }

            case TRAINER -> {
                context.put("scope", "ASSIGNED_BATCHES");
                context.put(
                        "description",
                        "Trainer with access restricted "
                        + "to authorized batch assignments."
                );
            }

            case LEARNER -> {
                context.put("scope", "OWN_ACCOUNT");
                context.put(
                        "description",
                        "Learner with access to personal "
                        + "attendance, leave and batch information."
                );
            }
        }

        return context;
    }
}