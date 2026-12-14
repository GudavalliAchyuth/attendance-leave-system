package com.calibo.attendance.integration;

import com.calibo.attendance.auth.entity.PasswordResetToken;
import com.calibo.attendance.auth.entity.RefreshToken;
import com.calibo.attendance.auth.repository.PasswordResetTokenRepository;
import com.calibo.attendance.auth.repository.RefreshTokenRepository;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.user.entity.User;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.*;

class AuthTokenRepositoryIntegrationTest
        extends RepositoryTestSupport {

    @Autowired
    private PasswordResetTokenRepository resetRepository;

    @Autowired
    private RefreshTokenRepository refreshRepository;

    private PasswordResetToken createResetToken(User user) {
        Instant issuedAt = Instant.now()
                .truncatedTo(ChronoUnit.SECONDS);

        return persist(new PasswordResetToken(
                user,
                "TEST_HASH_" + uniqueCode(),
                issuedAt.plusSeconds(900),
                issuedAt
        ));
    }

    private RefreshToken createRefreshToken(User user) {
        Instant issuedAt = Instant.now()
                .truncatedTo(ChronoUnit.SECONDS);

        return persist(new RefreshToken(
                user,
                "TEST_HASH_" + uniqueCode(),
                issuedAt.plusSeconds(604800),
                issuedAt
        ));
    }

    @Test
    void retrievePasswordResetTokenByHash() {
        var token = createResetToken(
                createUser(Role.LEARNER)
        );

        assertTrue(
                resetRepository.existsByTokenHash(
                        token.getTokenHash()
                )
        );

        assertEquals(
                token.getId(),
                resetRepository.findByTokenHash(
                        token.getTokenHash()
                ).orElseThrow().getId()
        );
    }

    @Test
    void consumePasswordResetTokenOnlyOnce() {
        var token = createResetToken(
                createUser(Role.LEARNER)
        );

        Instant usedAt =
                token.getCreatedAt().plusSeconds(1);

        assertEquals(
                1,
                resetRepository.consumeToken(
                        token.getTokenHash(), usedAt
                )
        );

        assertEquals(
                0,
                resetRepository.consumeToken(
                        token.getTokenHash(), usedAt
                )
        );

        assertTrue(
                resetRepository.findByTokenHash(
                        token.getTokenHash()
                ).orElseThrow().isUsed()
        );
    }

    @Test
    void rejectExpiredPasswordResetToken() {
        var token = createResetToken(
                createUser(Role.LEARNER)
        );

        assertEquals(
                0,
                resetRepository.consumeToken(
                        token.getTokenHash(),
                        token.getExpiresAt()
                )
        );
    }

    @Test
    void rejectResetTokenForInactiveUser() {
        var user = createUser(Role.LEARNER);
        var token = createResetToken(user);

        user.setActive(false);
        entityManager.flush();

        assertEquals(
                0,
                resetRepository.consumeToken(
                        token.getTokenHash(),
                        token.getCreatedAt().plusSeconds(1)
                )
        );
    }

    @Test
    void deleteUnusedResetTokens() {
        var user = createUser(Role.LEARNER);

        createResetToken(user);
        createResetToken(user);

        assertEquals(
                2,
                resetRepository.deleteUnusedTokensByUserId(
                        user.getId()
                )
        );
    }

    @Test
    void deleteExpiredResetTokens() {
        var token = createResetToken(
                createUser(Role.LEARNER)
        );

        assertEquals(
                1,
                resetRepository.deleteExpiredTokens(
                        token.getExpiresAt()
                )
        );
    }

    @Test
    void retrieveRefreshTokenByHash() {
        var token = createRefreshToken(
                createUser(Role.LEARNER)
        );

        assertTrue(
                refreshRepository.existsByTokenHash(
                        token.getTokenHash()
                )
        );

        assertEquals(
                token.getId(),
                refreshRepository.findByTokenHash(
                        token.getTokenHash()
                ).orElseThrow().getId()
        );
    }

    @Test
    void consumeRefreshTokenForRotationOnlyOnce() {
        var token = createRefreshToken(
                createUser(Role.LEARNER)
        );

        Instant revokedAt =
                token.getCreatedAt().plusSeconds(1);

        assertEquals(
                1,
                refreshRepository.consumeForRotation(
                        token.getTokenHash(), revokedAt
                )
        );

        assertEquals(
                0,
                refreshRepository.consumeForRotation(
                        token.getTokenHash(), revokedAt
                )
        );

        assertTrue(
                refreshRepository.findByTokenHash(
                        token.getTokenHash()
                ).orElseThrow().isRevoked()
        );
    }

    @Test
    void rejectExpiredRefreshTokenRotation() {
        var token = createRefreshToken(
                createUser(Role.LEARNER)
        );

        assertEquals(
                0,
                refreshRepository.consumeForRotation(
                        token.getTokenHash(),
                        token.getExpiresAt()
                )
        );
    }

    @Test
    void rejectRefreshTokenForInactiveUser() {
        var user = createUser(Role.LEARNER);
        var token = createRefreshToken(user);

        user.setActive(false);
        entityManager.flush();

        assertEquals(
                0,
                refreshRepository.consumeForRotation(
                        token.getTokenHash(),
                        token.getCreatedAt().plusSeconds(1)
                )
        );
    }

    @Test
    void revokeSingleRefreshToken() {
        var token = createRefreshToken(
                createUser(Role.LEARNER)
        );

        Instant revokedAt =
                token.getCreatedAt().plusSeconds(1);

        assertEquals(
                1,
                refreshRepository.revokeToken(
                        token.getTokenHash(), revokedAt
                )
        );

        assertEquals(
                0,
                refreshRepository.revokeToken(
                        token.getTokenHash(), revokedAt
                )
        );
    }

    @Test
    void revokeAllTokensForOneUser() {
        var user = createUser(Role.LEARNER);
        var another = createUser(Role.LEARNER);

        var first = createRefreshToken(user);
        createRefreshToken(user);
        createRefreshToken(another);

        Instant revokedAt =
                first.getCreatedAt().plusSeconds(1);

        assertEquals(
                2,
                refreshRepository.revokeAllUserTokens(
                        user.getId(), revokedAt
                )
        );

        assertEquals(
                0,
                refreshRepository
                        .countByUser_IdAndRevokedAtIsNullAndExpiresAtAfter(
                                user.getId(), revokedAt
                        )
        );

        assertEquals(
                1,
                refreshRepository
                        .countByUser_IdAndRevokedAtIsNullAndExpiresAtAfter(
                                another.getId(), revokedAt
                        )
        );
    }

    @Test
    void deleteExpiredRefreshTokens() {
        var token = createRefreshToken(
                createUser(Role.LEARNER)
        );

        assertEquals(
                1,
                refreshRepository.deleteExpiredTokens(
                        token.getExpiresAt()
                )
        );
    }

    @Test
    void retrieveTokensWithWriteLocks() {
        var user = createUser(Role.LEARNER);

        var reset = createResetToken(user);
        var refresh = createRefreshToken(user);

        flushAndClear();

        assertTrue(
                resetRepository.findByTokenHashForUpdate(
                        reset.getTokenHash()
                ).isPresent()
        );

        assertTrue(
                refreshRepository.findByTokenHashForUpdate(
                        refresh.getTokenHash()
                ).isPresent()
        );
    }
}