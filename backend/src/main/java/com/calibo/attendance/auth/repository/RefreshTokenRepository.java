package com.calibo.attendance.auth.repository;

import com.calibo.attendance.auth.entity.RefreshToken;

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
public interface RefreshTokenRepository
        extends JpaRepository<RefreshToken, Long> {

    Optional<RefreshToken> findByTokenHash(
            String tokenHash
    );

    boolean existsByTokenHash(String tokenHash);

    long countByUser_IdAndRevokedAtIsNullAndExpiresAtAfter(
            Long userId,
            Instant currentTime
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT t
            FROM RefreshToken t
            WHERE t.tokenHash = :tokenHash
            """)
    Optional<RefreshToken> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );

    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query("""
            UPDATE RefreshToken t
            SET t.revokedAt = :revokedAt
            WHERE t.tokenHash = :tokenHash
              AND t.revokedAt IS NULL
              AND t.createdAt <= :revokedAt
              AND t.expiresAt > :revokedAt
              AND t.user.id IN (
                    SELECT u.id
                    FROM User u
                    WHERE u.active = true
              )
            """)
    int consumeForRotation(
            @Param("tokenHash") String tokenHash,
            @Param("revokedAt") Instant revokedAt
    );

    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query("""
            UPDATE RefreshToken t
            SET t.revokedAt = :revokedAt
            WHERE t.tokenHash = :tokenHash
              AND t.revokedAt IS NULL
              AND t.createdAt <= :revokedAt
            """)
    int revokeToken(
            @Param("tokenHash") String tokenHash,
            @Param("revokedAt") Instant revokedAt
    );

    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query("""
            UPDATE RefreshToken t
            SET t.revokedAt = :revokedAt
            WHERE t.user.id = :userId
              AND t.revokedAt IS NULL
              AND t.createdAt <= :revokedAt
            """)
    int revokeAllUserTokens(
            @Param("userId") Long userId,
            @Param("revokedAt") Instant revokedAt
    );

    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query("""
            DELETE FROM RefreshToken t
            WHERE t.expiresAt <= :cutoff
            """)
    int deleteExpiredTokens(
            @Param("cutoff") Instant cutoff
    );
}