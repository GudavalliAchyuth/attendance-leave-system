package com.calibo.attendance.notification.repository;

import com.calibo.attendance.common.enums.NotificationType;
import com.calibo.attendance.notification.entity.Notification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    Optional<Notification> findByIdAndUser_Id(
            Long id,
            Long userId
    );

    Page<Notification>
    findByUser_IdOrderByCreatedAtDescIdDesc(
            Long userId,
            Pageable pageable
    );

    Page<Notification>
    findByUser_IdAndReadOrderByCreatedAtDescIdDesc(
            Long userId,
            boolean read,
            Pageable pageable
    );

    Page<Notification>
    findByUser_IdAndTypeOrderByCreatedAtDescIdDesc(
            Long userId,
            NotificationType type,
            Pageable pageable
    );

    long countByUser_IdAndReadFalse(Long userId);

    long countByUser_Id(Long userId);

    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query("""
            UPDATE Notification n
            SET n.read = true,
                n.readAt = :readAt
            WHERE n.user.id = :userId
              AND n.read = false
              AND n.createdAt <= :readAt
            """)
    int markAllAsRead(
            @Param("userId") Long userId,
            @Param("readAt") Instant readAt
    );

    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query("""
            UPDATE Notification n
            SET n.read = true,
                n.readAt = :readAt
            WHERE n.id = :id
              AND n.user.id = :userId
              AND n.read = false
              AND n.createdAt <= :readAt
            """)
    int markAsRead(
            @Param("id") Long id,
            @Param("userId") Long userId,
            @Param("readAt") Instant readAt
    );
}