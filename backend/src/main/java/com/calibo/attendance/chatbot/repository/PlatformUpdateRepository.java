package com.calibo.attendance.chatbot.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Repository
public class PlatformUpdateRepository {

    private static final Set<String> VALID_ROLES =
            Set.of("ADMIN", "TRAINER", "LEARNER");

    private final JdbcTemplate jdbcTemplate;

    public PlatformUpdateRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Map<String, Object>> findLatestUpdates(
            String role,
            int limit
    ) {
        validateRole(role);

        return jdbcTemplate.queryForList("""
                SELECT
                    id,
                    version,
                    update_type,
                    module_name,
                    title,
                    description,
                    published_at
                FROM platform_updates
                WHERE published = TRUE
                  AND published_at <= CURRENT_TIMESTAMP
                  AND target_role IN ('ALL', ?)
                ORDER BY published_at DESC, id DESC
                LIMIT ?
                """,
                role,
                normalizeLimit(limit)
        );
    }

    public List<Map<String, Object>> findUpdatesSince(
            String role,
            Instant since,
            int limit
    ) {
        validateRole(role);
        Objects.requireNonNull(since);

        return jdbcTemplate.queryForList("""
                SELECT
                    id,
                    version,
                    update_type,
                    module_name,
                    title,
                    description,
                    published_at
                FROM platform_updates
                WHERE published = TRUE
                  AND published_at >= ?
                  AND published_at <= CURRENT_TIMESTAMP
                  AND target_role IN ('ALL', ?)
                ORDER BY published_at DESC, id DESC
                LIMIT ?
                """,
                Timestamp.from(since),
                role,
                normalizeLimit(limit)
        );
    }

    public List<Map<String, Object>> findModuleUpdates(
            String role,
            String moduleName,
            int limit
    ) {
        validateRole(role);

        if (moduleName == null || moduleName.isBlank()) {
            throw new IllegalArgumentException(
                    "Module name is required."
            );
        }

        return jdbcTemplate.queryForList("""
                SELECT
                    id,
                    version,
                    update_type,
                    module_name,
                    title,
                    description,
                    published_at
                FROM platform_updates
                WHERE published = TRUE
                  AND published_at <= CURRENT_TIMESTAMP
                  AND target_role IN ('ALL', ?)
                  AND LOWER(module_name) = LOWER(?)
                ORDER BY published_at DESC, id DESC
                LIMIT ?
                """,
                role,
                moduleName.trim(),
                normalizeLimit(limit)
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
        return Math.max(1, Math.min(limit, 100));
    }
}