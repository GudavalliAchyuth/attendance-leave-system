package com.calibo.attendance.integration;

import com.calibo.attendance.auth.entity.RefreshToken;
import com.calibo.attendance.auth.model.IssuedRefreshToken;
import com.calibo.attendance.auth.service.SecureTokenService;
import com.calibo.attendance.auth.repository.RefreshTokenRepository;

import com.calibo.attendance.auth.service.PasswordService;
import com.calibo.attendance.auth.service.RefreshTokenService;
import com.calibo.attendance.auth.service.TokenHashService;
import com.calibo.attendance.auth.service.TokenRevocationService;
import com.calibo.attendance.auth.service.TokenRefreshService;

import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.UnauthorizedException;

import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import org.springframework.jdbc.core.JdbcTemplate;

import org.springframework.test.context.ActiveProfiles;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.temporal.ChronoUnit;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK
)
@ActiveProfiles("test")
class RefreshTokenConcurrencyTest {

    private static final String PASSWORD =
            "ConcurrencyTest@2026";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Autowired
    private TokenRefreshService tokenRefreshService;

    @Autowired
    private TokenRevocationService tokenRevocationService;

    @Autowired
    private TokenHashService tokenHashService;

    @Autowired
    private PasswordService passwordService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private Clock clock;

    private Long userId;

    private boolean databaseVerified;

    @BeforeEach
    void setUp() {

        assertEquals(
                "attendance_test_db",
                jdbcTemplate.queryForObject(
                        "SELECT current_database()",
                        String.class
                )
        );

        databaseVerified = true;

        String username =
                "concurrency_test_"
                        + UUID.randomUUID().toString()
                                .replace("-", "");

        User user = new User(
                username,
                username + "@example.com",
                passwordService.encode(PASSWORD),
                "Concurrency Test User",
                null,
                Role.ADMIN
        );

        userId = userRepository
                .saveAndFlush(user)
                .getId();
    }

    @AfterEach
    void cleanUp() {

        if (!databaseVerified || userId == null) {
            return;
        }

        jdbcTemplate.update(
                "DELETE FROM refresh_tokens WHERE user_id = ?",
                userId
        );

        jdbcTemplate.update(
                "DELETE FROM users WHERE id = ?",
                userId
        );
    }

    private IssuedRefreshToken issueToken() {

        return refreshTokenService.issueToken(userId);
    }

    private long activeTokenCount() {

        return refreshTokenRepository
                .countByUser_IdAndRevokedAtIsNullAndExpiresAtAfter(
                        userId,
                        clock.instant()
                );
    }

    private long totalTokenCount() {

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM refresh_tokens
                WHERE user_id = ?
                """,
                Long.class,
                userId
        );

        return count == null ? 0L : count;
    }

    private boolean isRevoked(String rawToken) {

        String hash =
                tokenHashService.hashToken(rawToken);

        return refreshTokenRepository
                .findByTokenHash(hash)
                .orElseThrow()
                .isRevoked();
    }

    private record RotationOutcome(
            boolean successful,
            String replacementToken) {
    }

    private RotationOutcome attemptRotation(
            String rawToken) {

        try {

            var result =
                    tokenRefreshService.refresh(rawToken);

            return new RotationOutcome(
                    true,
                    result.refreshToken().rawToken()
            );

        } catch (UnauthorizedException exception) {

            return new RotationOutcome(
                    false,
                    null
            );
        }
    }

    private <T> List<T> runConcurrently(
            List<Callable<T>> operations)
            throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(
                        operations.size()
                );

        CountDownLatch ready =
                new CountDownLatch(operations.size());

        CountDownLatch start =
                new CountDownLatch(1);

        List<Future<T>> futures =
                new ArrayList<>();

        try {

            for (Callable<T> operation : operations) {

                futures.add(
                        executor.submit(() -> {

                            ready.countDown();

                            if (!start.await(
                                    10,
                                    TimeUnit.SECONDS
                            )) {

                                throw new IllegalStateException(
                                        "Start signal timed out"
                                );
                            }

                            return operation.call();
                        })
                );
            }

            assertTrue(
                    ready.await(10, TimeUnit.SECONDS),
                    "Concurrent workers did not become ready"
            );

            start.countDown();

            List<T> results = new ArrayList<>();

            for (Future<T> future : futures) {

                results.add(
                        future.get(30, TimeUnit.SECONDS)
                );
            }

            return results;

        } finally {

            start.countDown();

            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(
                            40,
                            TimeUnit.SECONDS
                    ),
                    "Concurrent workers did not terminate"
            );
        }
    }

    @Autowired
    private SecureTokenService secureTokenService;

    @Test
    void shouldPersistIssueTimeAndAllowImmediateUpdates() {
        var user = userRepository.findById(userId).orElseThrow();
        // Deliberately separate issuance from insertion without sleeping.
        var issued = clock.instant().minusSeconds(60).truncatedTo(ChronoUnit.SECONDS)
                .plusNanos(123456999);
        var storedTime = issued.truncatedTo(ChronoUnit.MICROS);
        String first = tokenHashService.hashToken(secureTokenService.generateToken());
        String second = tokenHashService.hashToken(secureTokenService.generateToken());
        refreshTokenRepository.saveAndFlush(new RefreshToken(
                user, first, issued.plusSeconds(3600), issued));
        refreshTokenRepository.saveAndFlush(new RefreshToken(
                user, second, issued.plusSeconds(3600), issued));
        assertEquals(storedTime, refreshTokenRepository.findByTokenHash(first)
                .orElseThrow().getCreatedAt());
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            var before = storedTime.minus(1, ChronoUnit.MICROS);
            assertEquals(0, refreshTokenRepository.consumeForRotation(first, before));
            assertEquals(0, refreshTokenRepository.revokeToken(second, before));
            assertEquals(1, refreshTokenRepository.consumeForRotation(first, storedTime));
            assertEquals(1, refreshTokenRepository.revokeToken(second, storedTime));
            assertEquals(0, refreshTokenRepository.consumeForRotation(first, storedTime));
            assertEquals(0, refreshTokenRepository.revokeToken(second, storedTime));
        });
        assertEquals(0L, activeTokenCount());
    }

    @Test
    void shouldPersistOnlyRefreshTokenHash() {

        IssuedRefreshToken token = issueToken();

        String expectedHash =
                tokenHashService.hashToken(
                        token.rawToken()
                );

        var storedToken = refreshTokenRepository
                .findByTokenHash(expectedHash)
                .orElseThrow();

        assertEquals(
                expectedHash,
                storedToken.getTokenHash()
        );

        assertNotEquals(
                token.rawToken(),
                storedToken.getTokenHash()
        );

        assertEquals(
                64,
                storedToken.getTokenHash().length()
        );

        assertEquals(1L, activeTokenCount());
    }

    @Test
    void shouldValidateIssuedRefreshToken() {

        IssuedRefreshToken token = issueToken();

        assertEquals(
                userId,
                refreshTokenService.validateAndGetUserId(
                        token.rawToken()
                )
        );
    }

    @Test
    void shouldRotateTokenAndRevokeOriginal() {

        IssuedRefreshToken original = issueToken();

        IssuedRefreshToken replacement =
                refreshTokenService.rotateToken(
                        original.rawToken()
                );

        assertNotEquals(
                original.rawToken(),
                replacement.rawToken()
        );

        assertTrue(
                isRevoked(original.rawToken())
        );

        assertFalse(
                isRevoked(replacement.rawToken())
        );

        assertEquals(1L, activeTokenCount());

        assertEquals(2L, totalTokenCount());
    }

    @Test
    void shouldRejectPreviouslyConsumedToken() {

        IssuedRefreshToken original = issueToken();

        refreshTokenService.rotateToken(
                original.rawToken()
        );

        assertThrows(
                UnauthorizedException.class,
                () -> refreshTokenService.rotateToken(
                        original.rawToken()
                )
        );

        assertEquals(1L, activeTokenCount());

        assertEquals(2L, totalTokenCount());
    }

    @Test
    void shouldAllowOnlyOneOfTwoConcurrentRefreshes()
            throws Exception {

        IssuedRefreshToken original = issueToken();

        List<RotationOutcome> results =
                runConcurrently(
                        List.of(
                                () -> attemptRotation(
                                        original.rawToken()
                                ),
                                () -> attemptRotation(
                                        original.rawToken()
                                )
                        )
                );

        long successes = results.stream()
                .filter(RotationOutcome::successful)
                .count();

        assertEquals(1L, successes);

        assertEquals(1L, activeTokenCount());

        assertEquals(2L, totalTokenCount());

        assertTrue(
                isRevoked(original.rawToken())
        );

        String replacement = results.stream()
                .filter(RotationOutcome::successful)
                .findFirst()
                .orElseThrow()
                .replacementToken();

        assertEquals(
                userId,
                refreshTokenService.validateAndGetUserId(
                        replacement
                )
        );
    }

    @Test
    void shouldAllowOnlyOneOfFourConcurrentRefreshes()
            throws Exception {

        IssuedRefreshToken original = issueToken();

        List<Callable<RotationOutcome>> operations =
                new ArrayList<>();

        for (int index = 0; index < 4; index++) {

            operations.add(
                    () -> attemptRotation(
                            original.rawToken()
                    )
            );
        }

        List<RotationOutcome> results =
                runConcurrently(operations);

        long successes = results.stream()
                .filter(RotationOutcome::successful)
                .count();

        assertEquals(1L, successes);

        assertEquals(1L, activeTokenCount());

        assertEquals(2L, totalTokenCount());
    }

    @Test
    void shouldRotateIndependentTokensConcurrently()
            throws Exception {

        IssuedRefreshToken first = issueToken();

        IssuedRefreshToken second = issueToken();

        List<RotationOutcome> results =
                runConcurrently(
                        List.of(
                                () -> attemptRotation(
                                        first.rawToken()
                                ),
                                () -> attemptRotation(
                                        second.rawToken()
                                )
                        )
                );

        assertTrue(
                results.stream()
                        .allMatch(
                                RotationOutcome::successful
                        )
        );

        assertTrue(isRevoked(first.rawToken()));

        assertTrue(isRevoked(second.rawToken()));

        assertEquals(2L, activeTokenCount());

        assertEquals(4L, totalTokenCount());
    }

    @Test
    void shouldRollbackTokenRotationOnTransactionFailure() {

        IssuedRefreshToken original = issueToken();

        TransactionTemplate transaction =
                new TransactionTemplate(
                        transactionManager
                );

        assertThrows(
                IllegalStateException.class,
                () -> transaction.executeWithoutResult(
                        status -> {

                            refreshTokenService.rotateToken(
                                    original.rawToken()
                            );

                            throw new IllegalStateException(
                                    "Simulated transaction failure"
                            );
                        }
                )
        );

        assertFalse(
                isRevoked(original.rawToken())
        );

        assertEquals(1L, activeTokenCount());

        assertEquals(1L, totalTokenCount());

        assertEquals(
                userId,
                refreshTokenService.validateAndGetUserId(
                        original.rawToken()
                )
        );
    }

    @Test
    void shouldRollbackCompleteRefreshTransaction() {

        IssuedRefreshToken original = issueToken();

        TransactionTemplate transaction =
                new TransactionTemplate(
                        transactionManager
                );

        assertThrows(
                IllegalStateException.class,
                () -> transaction.executeWithoutResult(
                        status -> {

                            tokenRefreshService.refresh(
                                    original.rawToken()
                            );

                            throw new IllegalStateException(
                                    "Simulated refresh failure"
                            );
                        }
                )
        );

        assertFalse(
                isRevoked(original.rawToken())
        );

        assertEquals(1L, activeTokenCount());

        assertEquals(1L, totalTokenCount());
    }

    @Test
    void shouldRejectRevokedToken() {

        IssuedRefreshToken token = issueToken();

        tokenRevocationService.revokeRefreshToken(
                token.rawToken()
        );

        assertTrue(isRevoked(token.rawToken()));

        assertThrows(
                UnauthorizedException.class,
                () -> refreshTokenService.rotateToken(
                        token.rawToken()
                )
        );

        assertEquals(0L, activeTokenCount());
    }

    @Test
    void shouldHandleConcurrentRevocationIdempotently()
            throws Exception {

        IssuedRefreshToken token = issueToken();

        Callable<Boolean> revoke = () -> {

            tokenRevocationService.revokeRefreshToken(
                    token.rawToken()
            );

            return true;
        };

        List<Boolean> results =
                runConcurrently(
                        List.of(revoke, revoke)
                );

        assertTrue(
                results.stream()
                        .allMatch(Boolean::booleanValue)
        );

        assertTrue(isRevoked(token.rawToken()));

        assertEquals(0L, activeTokenCount());

        assertEquals(1L, totalTokenCount());
    }

    @Test
    void shouldRevokeAllUserTokens() {

        IssuedRefreshToken first = issueToken();

        IssuedRefreshToken second = issueToken();

        IssuedRefreshToken third = issueToken();

        int revoked =
                tokenRevocationService.revokeAllUserTokens(
                        userId
                );

        assertEquals(3, revoked);

        assertTrue(isRevoked(first.rawToken()));

        assertTrue(isRevoked(second.rawToken()));

        assertTrue(isRevoked(third.rawToken()));

        assertEquals(0L, activeTokenCount());
    }

    @Test
    void shouldMaintainIntegrityDuringConcurrentRotationAndRevocation()
            throws Exception {

        IssuedRefreshToken original = issueToken();

        Callable<RotationOutcome> rotate =
                () -> attemptRotation(
                        original.rawToken()
                );

        Callable<RotationOutcome> revoke = () -> {

            tokenRevocationService.revokeRefreshToken(
                    original.rawToken()
            );

            return new RotationOutcome(false, null);
        };

        List<RotationOutcome> results =
                runConcurrently(
                        List.of(rotate, revoke)
                );

        assertTrue(
                isRevoked(original.rawToken())
        );

        long successfulRotations =
                results.stream()
                        .filter(RotationOutcome::successful)
                        .count();

        assertTrue(successfulRotations <= 1);

        assertEquals(
                successfulRotations,
                activeTokenCount()
        );

        assertEquals(
                1L + successfulRotations,
                totalTokenCount()
        );
    }

    @Test
    void shouldRejectRefreshForDeactivatedAccount() {

        IssuedRefreshToken token = issueToken();

        User user = userRepository
                .findById(userId)
                .orElseThrow();

        user.setActive(false);

        userRepository.saveAndFlush(user);

        assertThrows(
                UnauthorizedException.class,
                () -> tokenRefreshService.refresh(
                        token.rawToken()
                )
        );

        assertEquals(1L, totalTokenCount());
    }

    @Test
    void shouldRejectTokenIssuanceForInactiveUser() {

        User user = userRepository
                .findById(userId)
                .orElseThrow();

        user.setActive(false);

        userRepository.saveAndFlush(user);

        assertThrows(
                UnauthorizedException.class,
                () -> refreshTokenService.issueToken(userId)
        );

        assertEquals(0L, totalTokenCount());
    }

    @Test
    void shouldRejectUnknownRefreshToken() {

        assertThrows(
                UnauthorizedException.class,
                () -> refreshTokenService.rotateToken(
                        "A".repeat(43)
                )
        );

        assertEquals(0L, totalTokenCount());
    }
}