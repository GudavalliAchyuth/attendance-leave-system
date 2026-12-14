package com.calibo.attendance.integration;

import com.calibo.attendance.auth.entity.PasswordResetToken;
import com.calibo.attendance.auth.entity.RefreshToken;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.user.entity.User;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@ActiveProfiles("test")
@Transactional
class AuthTokenIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void verifyTestDatabase() {

        String databaseName = (String) entityManager
                .createNativeQuery(
                        "SELECT current_database()"
                )
                .getSingleResult();

        assertEquals(
                "attendance_test_db",
                databaseName
        );
    }

    // Reusable persistence method

    private <T> T persist(T entity) {

        entityManager.persist(entity);
        entityManager.flush();

        return entity;
    }

    // Create fictional user

    private User createUser() {

        String suffix = UUID.randomUUID()
                .toString()
                .replace("-", "");

        return persist(new User(
                "test_" + suffix,
                suffix + "@example.test",
                "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                "Integration Test User",
                null,
                Role.LEARNER
        ));
    }

    // Generate unique fictional token hash

    private String createTestTokenHash() {

        return "TEST_HASH_"
                + UUID.randomUUID();
    }

    // Create password reset token

    private PasswordResetToken createResetToken(
            User user
    ) {

        Instant issuedAt = Instant.now()
                .truncatedTo(ChronoUnit.SECONDS);

        Instant expiresAt = issuedAt
                .plus(15, ChronoUnit.MINUTES);

        return persist(new PasswordResetToken(
                user,
                createTestTokenHash(),
                expiresAt,
                issuedAt
        ));
    }

    // Create refresh token

    private RefreshToken createRefreshToken(
            User user
    ) {

        Instant issuedAt = Instant.now()
                .truncatedTo(ChronoUnit.SECONDS);

        Instant expiresAt = issuedAt
                .plus(7, ChronoUnit.DAYS);

        return persist(new RefreshToken(
                user,
                createTestTokenHash(),
                expiresAt,
                issuedAt
        ));
    }

    // IT36 - Password reset token persistence

    @Test
    void shouldPersistPasswordResetToken() {

        User user = createUser();

        PasswordResetToken token =
                createResetToken(user);

        Long tokenId = token.getId();

        String tokenHash = token.getTokenHash();

        Instant expiresAt = token.getExpiresAt();

        entityManager.clear();

        PasswordResetToken saved =
                entityManager.find(
                        PasswordResetToken.class,
                        tokenId
                );

        assertNotNull(saved);

        assertEquals(
                user.getId(),
                saved.getUser().getId()
        );

        assertEquals(
                tokenHash,
                saved.getTokenHash()
        );

        assertEquals(
                expiresAt,
                saved.getExpiresAt()
        );

        assertNotNull(saved.getCreatedAt());
        assertNull(saved.getUsedAt());

        assertFalse(saved.isUsed());

        assertTrue(
                saved.isUsable(
                        saved.getCreatedAt()
                                .plusSeconds(1)
                )
        );
    }

    // IT37 - Password reset token expiration

    @Test
    void shouldDetectPasswordResetTokenExpiration() {

        User user = createUser();

        PasswordResetToken token =
                createResetToken(user);

        Long tokenId = token.getId();

        entityManager.clear();

        PasswordResetToken saved =
                entityManager.find(
                        PasswordResetToken.class,
                        tokenId
                );

        Instant expiry = saved.getExpiresAt();

        assertFalse(
                saved.isExpired(
                        expiry.minusSeconds(1)
                )
        );

        assertTrue(
                saved.isExpired(expiry)
        );

        assertTrue(
                saved.isExpired(
                        expiry.plusSeconds(1)
                )
        );

        assertFalse(saved.isUsable(expiry));
    }

    // IT38 - Mark reset token as used

    @Test
    void shouldMarkPasswordResetTokenAsUsed() {

        User user = createUser();

        PasswordResetToken token =
                createResetToken(user);

        Long tokenId = token.getId();

        Instant usedAt = token.getCreatedAt()
                .plusSeconds(1);

        token.markAsUsed(usedAt);

        entityManager.flush();
        entityManager.clear();

        PasswordResetToken saved =
                entityManager.find(
                        PasswordResetToken.class,
                        tokenId
                );

        assertTrue(saved.isUsed());

        assertEquals(
                usedAt,
                saved.getUsedAt()
        );

        assertFalse(
                saved.isUsable(
                        usedAt.plusSeconds(1)
                )
        );
    }

    // IT39 - Prevent reset token reuse

    @Test
    void shouldPreventPasswordResetTokenReuse() {

        User user = createUser();

        PasswordResetToken token =
                createResetToken(user);

        Long tokenId = token.getId();

        Instant usedAt = token.getCreatedAt()
                .plusSeconds(1);

        token.markAsUsed(usedAt);

        entityManager.flush();
        entityManager.clear();

        PasswordResetToken saved =
                entityManager.find(
                        PasswordResetToken.class,
                        tokenId
                );

        assertThrows(
                IllegalStateException.class,
                () -> saved.markAsUsed(
                        usedAt.plusSeconds(1)
                )
        );

        assertEquals(
                usedAt,
                saved.getUsedAt()
        );
    }

    // IT40 - Reject expired reset token

    @Test
    void shouldRejectExpiredPasswordResetToken() {

        User user = createUser();

        PasswordResetToken token =
                createResetToken(user);

        Instant expiredTime = token.getExpiresAt()
                .plusSeconds(1);

        assertThrows(
                IllegalStateException.class,
                () -> token.markAsUsed(
                        expiredTime
                )
        );

        assertFalse(token.isUsed());
        assertNull(token.getUsedAt());
    }

    // IT41 - Refresh token persistence

    @Test
    void shouldPersistRefreshToken() {

        User user = createUser();

        RefreshToken token =
                createRefreshToken(user);

        Long tokenId = token.getId();

        String tokenHash = token.getTokenHash();

        Instant expiresAt = token.getExpiresAt();

        entityManager.clear();

        RefreshToken saved =
                entityManager.find(
                        RefreshToken.class,
                        tokenId
                );

        assertNotNull(saved);

        assertEquals(
                user.getId(),
                saved.getUser().getId()
        );

        assertEquals(
                tokenHash,
                saved.getTokenHash()
        );

        assertEquals(
                expiresAt,
                saved.getExpiresAt()
        );

        assertNotNull(saved.getCreatedAt());
        assertNull(saved.getRevokedAt());

        assertFalse(saved.isRevoked());

        assertTrue(
                saved.isUsable(
                        saved.getCreatedAt()
                                .plusSeconds(1)
                )
        );
    }

    // IT42 - Refresh token expiration

    @Test
    void shouldDetectRefreshTokenExpiration() {

        User user = createUser();

        RefreshToken token =
                createRefreshToken(user);

        Long tokenId = token.getId();

        entityManager.clear();

        RefreshToken saved =
                entityManager.find(
                        RefreshToken.class,
                        tokenId
                );

        Instant expiry = saved.getExpiresAt();

        assertFalse(
                saved.isExpired(
                        expiry.minusSeconds(1)
                )
        );

        assertTrue(
                saved.isExpired(expiry)
        );

        assertTrue(
                saved.isExpired(
                        expiry.plusSeconds(1)
                )
        );

        assertFalse(saved.isUsable(expiry));
    }

    // IT43 - Refresh token revocation

    @Test
    void shouldRevokeRefreshToken() {

        User user = createUser();

        RefreshToken token =
                createRefreshToken(user);

        Long tokenId = token.getId();

        Instant revokedAt = token.getCreatedAt()
                .plusSeconds(1);

        token.revoke(revokedAt);

        entityManager.flush();
        entityManager.clear();

        RefreshToken saved =
                entityManager.find(
                        RefreshToken.class,
                        tokenId
                );

        assertTrue(saved.isRevoked());

        assertEquals(
                revokedAt,
                saved.getRevokedAt()
        );

        assertFalse(
                saved.isUsable(
                        revokedAt.plusSeconds(1)
                )
        );
    }

    // IT44 - Repeated revocation handling

    @Test
    void shouldPreserveOriginalRevocationTime() {

        User user = createUser();

        RefreshToken token =
                createRefreshToken(user);

        Long tokenId = token.getId();

        Instant firstRevocation = token
                .getCreatedAt()
                .plusSeconds(1);

        token.revoke(firstRevocation);

        entityManager.flush();

        token.revoke(
                firstRevocation.plusSeconds(10)
        );

        entityManager.flush();
        entityManager.clear();

        RefreshToken saved =
                entityManager.find(
                        RefreshToken.class,
                        tokenId
                );

        assertTrue(saved.isRevoked());

        assertEquals(
                firstRevocation,
                saved.getRevokedAt()
        );
    }

    // IT45 - Inactive user token protection

    @Test
    void shouldRejectTokensForInactiveUser() {

        User user = createUser();

        PasswordResetToken resetToken =
                createResetToken(user);

        RefreshToken refreshToken =
                createRefreshToken(user);

        Long resetTokenId = resetToken.getId();

        Long refreshTokenId =
                refreshToken.getId();

        user.setActive(false);

        entityManager.flush();
        entityManager.clear();

        PasswordResetToken savedResetToken =
                entityManager.find(
                        PasswordResetToken.class,
                        resetTokenId
                );

        RefreshToken savedRefreshToken =
                entityManager.find(
                        RefreshToken.class,
                        refreshTokenId
                );

        Instant checkTime = savedResetToken
                .getCreatedAt()
                .plusSeconds(5);

        assertFalse(
                savedResetToken.getUser().isActive()
        );

        assertFalse(
                savedRefreshToken.getUser().isActive()
        );

        assertFalse(
                savedResetToken.isUsable(checkTime)
        );

        assertFalse(
                savedRefreshToken.isUsable(checkTime)
        );
    }
}