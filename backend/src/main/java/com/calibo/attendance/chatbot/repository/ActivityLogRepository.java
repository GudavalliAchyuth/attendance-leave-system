package com.calibo.attendance.chatbot.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Repository
public class ActivityLogRepository {

    private final JdbcTemplate jdbcTemplate;

    public ActivityLogRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void recordActivity(
            Long actorUserId,
            Long affectedUserId,
            String eventType,
            String moduleName,
            String entityType,
            Long entityId,
            String title,
            String description
    ) {
        jdbcTemplate.update("""
                INSERT INTO activity_logs (
                    actor_user_id,
                    affected_user_id,
                    event_type,
                    module_name,
                    entity_type,
                    entity_id,
                    title,
                    description
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                actorUserId,
                affectedUserId,
                eventType,
                moduleName,
                entityType,
                entityId,
                title,
                description
        );
    }

    public List<Map<String, Object>> findUserActivities(
            Long userId,
            Instant since,
            int limit
    ) {
        Objects.requireNonNull(userId);
        Objects.requireNonNull(since);

        return jdbcTemplate.queryForList("""
                SELECT
                    id,
                    event_type,
                    module_name,
                    title,
                    description,
                    created_at
                FROM activity_logs
                WHERE affected_user_id = ?
                  AND created_at >= ?
                ORDER BY created_at DESC, id DESC
                LIMIT ?
                """,
                userId,
                Timestamp.from(since),
                normalizeLimit(limit)
        );
    }

    public List<Map<String, Object>> findAcademyActivities(
            Instant since,
            int limit
    ) {
        Objects.requireNonNull(since);

        return jdbcTemplate.queryForList("""
                SELECT
                    id,
                    event_type,
                    module_name,
                    title,
                    description,
                    created_at
                FROM activity_logs
                WHERE created_at >= ?
                ORDER BY created_at DESC, id DESC
                LIMIT ?
                """,
                Timestamp.from(since),
                normalizeLimit(limit)
        );
    }

    public List<Map<String, Object>> summarizeUserActivities(
            Long userId,
            Instant since
    ) {
        Objects.requireNonNull(userId);
        Objects.requireNonNull(since);

        return jdbcTemplate.queryForList("""
                SELECT
                    event_type,
                    module_name,
                    COUNT(*) AS event_count
                FROM activity_logs
                WHERE affected_user_id = ?
                  AND created_at >= ?
                GROUP BY event_type, module_name
                ORDER BY event_count DESC
                """,
                userId,
                Timestamp.from(since)
        );
    }

    public List<Map<String, Object>> summarizeAcademyActivities(
            Instant since
    ) {
        Objects.requireNonNull(since);

        return jdbcTemplate.queryForList("""
                SELECT
                    event_type,
                    module_name,
                    COUNT(*) AS event_count
                FROM activity_logs
                WHERE created_at >= ?
                GROUP BY event_type, module_name
                ORDER BY event_count DESC
                """,
                Timestamp.from(since)
        );
    }

    private int normalizeLimit(int limit) {
        return Math.max(1, Math.min(limit, 100));
    }
}