package com.calibo.attendance.auth.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class AuthRateLimiter {
    private static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int MAX_KEYS = 10000;
    private final Clock clock;
    private final Map<String, Bucket> buckets = new HashMap<>();

    public AuthRateLimiter(Clock clock) {
        this.clock = clock;
    }

    private static final class Bucket {
        final Instant expires;
        int attempts;
        Bucket(Instant expires) { this.expires = expires; }
    }

    public static final class Limited extends RuntimeException {
        private final long retryAfterSeconds;
        public Limited(long retryAfterSeconds) {
            super("Too many authentication requests");
            this.retryAfterSeconds = retryAfterSeconds;
        }
        public long retryAfterSeconds() { return retryAfterSeconds; }
    }

    private static String key(String scope, String identifier) {
        String normalized = identifier == null ? "" : identifier.strip().toLowerCase(Locale.ROOT);
        if (normalized.length() > 255) normalized = "";
        return scope + ":" + normalized;
    }

    public synchronized void passwordAttempt(String identifier) {
        reserve(key("password", identifier), 5);
    }

    public synchronized void passwordSucceeded(String identifier) {
        buckets.remove(key("password", identifier));
    }

    public synchronized void recoveryAttempt(String identifier) {
        reserve(key("recovery", identifier), 3);
    }

    private void reserve(String key, int limit) {
        Instant now = clock.instant();
        Bucket bucket = buckets.get(key);
        if (bucket != null && !now.isBefore(bucket.expires)) {
            buckets.remove(key);
            bucket = null;
        }
        if (bucket == null) {
            if (buckets.size() >= MAX_KEYS) {
                buckets.values().removeIf(value -> !now.isBefore(value.expires));
                if (buckets.size() >= MAX_KEYS) throw new Limited(60);
            }
            bucket = new Bucket(now.plus(WINDOW));
            buckets.put(key, bucket);
        }
        if (bucket.attempts >= limit) {
            long millis = Duration.between(now, bucket.expires).toMillis();
            throw new Limited(Math.max(1, (millis + 999) / 1000));
        }
        bucket.attempts++;
    }
}
