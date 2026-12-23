package com.calibo.attendance.auth.security;

import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class AuthRateLimiterTest {
    private static final class TestClock extends Clock {
        private Instant now = Instant.parse("2026-12-23T00:00:00Z");
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return Clock.fixed(now, zone); }
        public Instant instant() { return now; }
        void advance(long seconds) { now = now.plusSeconds(seconds); }
    }
    private final TestClock clock = new TestClock();
    private final AuthRateLimiter limiter = new AuthRateLimiter(clock);

    @Test void sixthPasswordAttemptIsBlocked() {
        for (int i = 0; i < 5; i++) limiter.passwordAttempt("learner");
        var error = assertThrows(AuthRateLimiter.Limited.class,
                () -> limiter.passwordAttempt("learner"));
        assertEquals(900L, error.retryAfterSeconds());
    }
    @Test void identifierNormalizationAndIsolation() {
        for (int i = 0; i < 5; i++) limiter.passwordAttempt(" Learner ");
        assertThrows(AuthRateLimiter.Limited.class, () -> limiter.passwordAttempt("LEARNER"));
        assertDoesNotThrow(() -> limiter.passwordAttempt("other"));
    }
    @Test void successfulPasswordClearsCounter() {
        for (int i = 0; i < 5; i++) limiter.passwordAttempt("learner");
        limiter.passwordSucceeded("LEARNER");
        for (int i = 0; i < 5; i++) limiter.passwordAttempt("learner");
        assertThrows(AuthRateLimiter.Limited.class, () -> limiter.passwordAttempt("learner"));
    }
    @Test void restrictionExpires() {
        for (int i = 0; i < 5; i++) limiter.passwordAttempt("learner");
        clock.advance(899);
        assertEquals(1L, assertThrows(AuthRateLimiter.Limited.class,
                () -> limiter.passwordAttempt("learner")).retryAfterSeconds());
        clock.advance(1);
        assertDoesNotThrow(() -> limiter.passwordAttempt("learner"));
    }
    @Test void recoveryHasSeparateLimit() {
        for (int i = 0; i < 3; i++) limiter.recoveryAttempt("user@example.com");
        assertThrows(AuthRateLimiter.Limited.class, () -> limiter.recoveryAttempt("USER@example.com"));
        assertDoesNotThrow(() -> limiter.passwordAttempt("user@example.com"));
    }
    @Test void concurrentAttemptsRespectLimit() throws Exception {
        var pool = Executors.newFixedThreadPool(8);
        var accepted = new AtomicInteger();
        try {
            var tasks = new java.util.ArrayList<Future<?>>();
            for (int i = 0; i < 40; i++) tasks.add(pool.submit(() -> {
                try { limiter.passwordAttempt("learner"); accepted.incrementAndGet(); }
                catch (AuthRateLimiter.Limited expected) { }
            }));
            for (var task : tasks) task.get(5, TimeUnit.SECONDS);
            assertEquals(5, accepted.get());
        } finally { pool.shutdownNow(); }
    }
    @Test void storageIsBoundedAndExpiredEntriesReclaimed() {
        for (int i = 0; i < 10000; i++) limiter.passwordAttempt("user" + i);
        assertThrows(AuthRateLimiter.Limited.class, () -> limiter.passwordAttempt("overflow"));
        clock.advance(900);
        assertDoesNotThrow(() -> limiter.passwordAttempt("overflow"));
    }
}
