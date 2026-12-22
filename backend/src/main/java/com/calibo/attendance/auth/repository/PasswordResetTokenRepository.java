package com.calibo.attendance.auth.repository;

import com.calibo.attendance.auth.entity.PasswordResetToken;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface PasswordResetTokenRepository
        extends JpaRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findByTokenHash(
            String tokenHash
    );

    boolean existsByUser_IdAndCreatedAtAfter(Long userId, Instant cutoff);

    boolean existsByTokenHash(String tokenHash);

    long countByUser_IdAndUsedAtIsNullAndExpiresAtAfter(
            Long userId,
            Instant currentTime
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT t
            FROM PasswordResetToken t
            WHERE t.tokenHash = :tokenHash
            """)
    Optional<PasswordResetToken> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );

    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query("""
            UPDATE PasswordResetToken t
            SET t.usedAt = :usedAt
            WHERE t.tokenHash = :tokenHash
              AND t.usedAt IS NULL
              AND t.createdAt <= :usedAt
              AND t.expiresAt > :usedAt
              AND t.user.id IN (
                    SELECT u.id
                    FROM User u
                    WHERE u.active = true
              )
            """)
    int consumeToken(
            @Param("tokenHash") String tokenHash,
            @Param("usedAt") Instant usedAt
    );

    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query("""
            DELETE FROM PasswordResetToken t
            WHERE t.user.id = :userId
              AND t.usedAt IS NULL
            """)
    int deleteUnusedTokensByUserId(
            @Param("userId") Long userId
    );

    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query("""
            DELETE FROM PasswordResetToken t
            WHERE t.expiresAt <= :cutoff
            """)
    int deleteExpiredTokens(
            @Param("cutoff") Instant cutoff
    );
}
