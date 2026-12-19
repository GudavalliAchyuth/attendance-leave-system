package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.chatbot.repository.ChatbotKnowledgeRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ChatbotKnowledgeService {

    private static final Set<String> STOP_WORDS = Set.of(
            "what", "which", "when", "where", "who",
            "why", "how", "the", "this", "that",
            "are", "was", "were", "have", "has",
            "can", "could", "would", "should",
            "please", "tell", "about", "show",
            "does", "did", "with", "from",
            "for", "and", "you", "your", "my",
            "our", "get", "give", "know"
    );

    private final AuthorizationService authorizationService;
    private final ChatbotKnowledgeRepository knowledgeRepository;

    public ChatbotKnowledgeService(
            AuthorizationService authorizationService,
            ChatbotKnowledgeRepository knowledgeRepository
    ) {
        this.authorizationService = authorizationService;
        this.knowledgeRepository = knowledgeRepository;
    }

    public List<Map<String, Object>> search(
            String question
    ) {
        String role = authorizationService
                .getCurrentUser()
                .role()
                .name();

        if (question == null || question.isBlank()) {
            return List.of();
        }

        if (question.length() > 500) {
            throw new IllegalArgumentException(
                    "Question cannot exceed 500 characters."
            );
        }

        var results = knowledgeRepository.searchKnowledge(
                question, role, 8
        );

        if (!results.isEmpty()) {
            return results;
        }

        String fallbackQuery = Arrays.stream(
                        question.toLowerCase(Locale.ROOT)
                                .split("[^\\p{L}\\p{N}]+")
                )
                .filter(word -> word.length() >= 3)
                .filter(word -> !STOP_WORDS.contains(word))
                .distinct()
                .limit(8)
                .collect(Collectors.joining(" OR "));

        if (fallbackQuery.isBlank()) {
            return List.of();
        }

        return knowledgeRepository.searchKnowledge(
                fallbackQuery, role, 8
        );
    }

    public Map<String, Object> getAvailableModules() {

        String role = authorizationService
                .getCurrentUser()
                .role()
                .name();

        var modules = knowledgeRepository
                .findAvailableModules(role);

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("role", role);
        result.put("moduleCount", modules.size());
        result.put("modules", modules);

        result.put(
                "note",
                "Some operations depend on current settings "
                + "and resource-level permissions."
        );

        return result;
    }

    public List<Map<String, Object>> getModuleKnowledge(
            String moduleName
    ) {
        String role = authorizationService
                .getCurrentUser()
                .role()
                .name();

        return knowledgeRepository.findModuleKnowledge(
                moduleName, role, 15
        );
    }

    public List<Map<String, Object>> getKnowledgeByKey(
            String knowledgeKey
    ) {
        String role = authorizationService
                .getCurrentUser()
                .role()
                .name();

        return knowledgeRepository.findByKnowledgeKey(
                knowledgeKey, role
        );
    }
}