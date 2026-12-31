package com.calibo.attendance.chatbot.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Repository
public class ChatbotKnowledgeRepository {

    private static final Set<String> VALID_ROLES =
            Set.of("ADMIN", "TRAINER", "LEARNER");

    private final JdbcTemplate jdbcTemplate;

    public ChatbotKnowledgeRepository(
            JdbcTemplate jdbcTemplate
    ) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Map<String, Object>> searchKnowledge(
            String question,
            String role,
            int limit
    ) {
        validateRole(role);

        if (question == null || question.isBlank()) {
            return List.of();
        }

        String query = question.trim();

        if (query.length() > 500) {
            throw new IllegalArgumentException(
                    "Search query cannot exceed 500 characters."
            );
        }

        return jdbcTemplate.queryForList("""
                SELECT
                    knowledge_key,
                    module_name,
                    category,
                    title,
                    content,
                    navigation_path,
                    source_reference,
                    version,
                    ts_rank(
                        search_vector,
                        websearch_to_tsquery('english', ?)
                    ) AS relevance
                FROM chatbot_knowledge
                WHERE active = TRUE
                  AND target_role IN ('ALL', ?)
                  AND search_vector @@
                      websearch_to_tsquery('english', ?)
                ORDER BY relevance DESC, id DESC
                LIMIT ?
                """,
                query,
                role,
                query,
                normalizeLimit(limit)
        );
    }

    // Include every active module and business rule visible to this role.
    public List<Map<String, Object>> assistantReference(String role) {
        validateRole(role);
        return jdbcTemplate.queryForList("""
                SELECT title, content, navigation_path
                FROM chatbot_knowledge
                WHERE active = TRUE AND target_role IN ('ALL', ?)
                ORDER BY module_name, knowledge_key
                """, role);
    }

    public List<Map<String, Object>> findAvailableModules(
            String role
    ) {
        validateRole(role);

        return jdbcTemplate.queryForList("""
                SELECT
                    knowledge_key,
                    module_name,
                    title,
                    content,
                    navigation_path
                FROM chatbot_knowledge
                WHERE active = TRUE
                  AND category = 'MODULE'
                  AND target_role IN ('ALL', ?)
                ORDER BY module_name, title
                """,
                role
        );
    }

    public List<Map<String, Object>> findModuleKnowledge(
            String moduleName,
            String role,
            int limit
    ) {
        validateRole(role);

        if (moduleName == null || moduleName.isBlank()) {
            return List.of();
        }

        return jdbcTemplate.queryForList("""
                SELECT
                    knowledge_key,
                    module_name,
                    category,
                    title,
                    content,
                    navigation_path,
                    source_reference,
                    version
                FROM chatbot_knowledge
                WHERE active = TRUE
                  AND target_role IN ('ALL', ?)
                  AND LOWER(module_name) = LOWER(?)
                ORDER BY category, title
                LIMIT ?
                """,
                role,
                moduleName.trim(),
                normalizeLimit(limit)
        );
    }

    public List<Map<String, Object>> findByKnowledgeKey(
            String knowledgeKey,
            String role
    ) {
        validateRole(role);

        if (knowledgeKey == null || knowledgeKey.isBlank()) {
            return List.of();
        }

        return jdbcTemplate.queryForList("""
                SELECT
                    knowledge_key,
                    module_name,
                    category,
                    title,
                    content,
                    navigation_path,
                    source_reference,
                    version
                FROM chatbot_knowledge
                WHERE active = TRUE
                  AND knowledge_key = ?
                  AND target_role IN ('ALL', ?)
                """,
                knowledgeKey.trim(),
                role
        );
    }

    private void validateRole(String role) {
        if (role == null || !VALID_ROLES.contains(role)) {
            throw new IllegalArgumentException(
                    "Invalid user role."
            );
        }
    }

    private int normalizeLimit(int limit) {
        return Math.max(1, Math.min(limit, 20));
    }
}