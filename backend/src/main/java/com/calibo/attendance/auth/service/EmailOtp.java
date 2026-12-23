package com.calibo.attendance.auth.service;

import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.*;
import java.util.concurrent.*;

@Service
public class EmailOtp {
    public static final class Rejected extends RuntimeException {}

    private final JdbcTemplate db;
    private final TransactionTemplate tx;
    private final UserRepository users;
    private final OtpMailer mailer;
    private final Clock clock;
    private final String key;
    private final SecureRandom random = new SecureRandom();
    private final ThreadPoolExecutor executor = new ThreadPoolExecutor(2, 2, 30, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(24), Thread.ofPlatform().daemon().factory(),
            new ThreadPoolExecutor.AbortPolicy());

    public EmailOtp(JdbcTemplate db, TransactionTemplate tx, UserRepository users,
                    OtpMailer mailer, Clock clock, @Value("${EMAIL_OTP_SECRET:}") String key) {
        this.db = db;
        this.tx = tx;
        this.users = users;
        this.mailer = mailer;
        this.clock = clock;
        this.key = key;
    }

    public boolean ready() { return key.length() >= 32 && mailer.ready(); }

    public static boolean usable(String email) {
        if (email == null || !email.strip().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) return false;
        String domain = email.strip().split("@")[1].toLowerCase(Locale.ROOT);
        return !domain.matches("(.+\\.)?example\\.(com|net|org)|.*\\.(example|test|invalid|localhost)");
    }

    private boolean eligible(User u, boolean first) {
        return ready() && u.isActive() && u.emailLoginEnabled() && usable(u.getEmail())
                && (first ? u.requiresEmailOtp() && u.initialPasswordValidAt(clock.instant())
                          : !u.requiresInitialChange());
    }

    public void revoke(Long id) {
        db.update("UPDATE public.email_otp SET digest = NULL WHERE user_id = ?", id);
    }

    public void enqueue(String identifier, boolean first) {
        if (!ready()) return;
        try {
            executor.execute(() -> {
                try {
                    send(identifier, first);
                } catch (Exception error) {
                    org.slf4j.LoggerFactory.getLogger(EmailOtp.class).warn("Email sign-in delivery failed");
                }
            });
        } catch (RejectedExecutionException error) {
            org.slf4j.LoggerFactory.getLogger(EmailOtp.class).warn("Email sign-in queue unavailable; request not queued");
        }
    }

    @PreDestroy
    void stop() { executor.shutdownNow(); }

    private record Message(String address, String code) {
        @Override public String toString() { return "[redacted]"; }
    }

    // Run delivery outside the database transaction, after the challenge commits.
    void send(String identifier, boolean first) {
        Message message = tx.execute(status -> {
            Optional<User> found = identifier.contains("@") ? users.lockByEmail(identifier)
                    : first ? users.lockByUsername(identifier) : Optional.empty();
            if (found.isEmpty() || !eligible(found.get(), first)) return null;
            User u = found.get();
            String code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
            String nonce = UUID.randomUUID().toString();
            int issued = db.update("""
                    INSERT INTO public.email_otp AS e(user_id, digest, nonce, issued_at, window_start, sends)
                    VALUES (?, ?, ?, now(), now(), 1)
                    ON CONFLICT (user_id) DO UPDATE SET
                      digest = excluded.digest, nonce = excluded.nonce, issued_at = now(), attempts = 0,
                      window_start = CASE WHEN e.window_start <= now()-interval '1 hour'
                                          THEN now() ELSE e.window_start END,
                      sends = CASE WHEN e.window_start <= now()-interval '1 hour' THEN 1 ELSE e.sends+1 END
                    WHERE e.issued_at <= now()-interval '60 seconds'
                      AND (e.sends < 5 OR e.window_start <= now()-interval '1 hour')
                    """, u.getId(), digest(u, first, nonce, code), nonce);
            return issued == 1 ? new Message(u.getEmail(), code) : null;
        });
        if (message != null) mailer.send(message.address(), message.code(), first);
    }

    // Caller holds the user lock. Rejected attempts must commit, even on HTTP 401.
    void verify(User u, boolean first, String code) {
        if (!eligible(u, first) || code == null || !code.matches("[0-9]{6}")) throw new Rejected();
        var matches = db.query("""
                UPDATE public.email_otp SET attempts = attempts + 1
                WHERE user_id = ? AND nonce NOT LIKE 'setup:%' AND attempts < 5 AND digest IS NOT NULL
                  AND issued_at > clock_timestamp()-interval '5 minutes'
                RETURNING digest, nonce
                """, (rs, n) -> MessageDigest.isEqual(
                        rs.getString(1).getBytes(StandardCharsets.US_ASCII),
                        digest(u, first, rs.getString(2), code).getBytes(StandardCharsets.US_ASCII)), u.getId());
        if (matches.isEmpty() || !matches.getFirst()) throw new Rejected();
        db.update("UPDATE public.email_otp SET digest = NULL WHERE user_id = ?", u.getId());
    }

    // Only one challenge per account. Replace the consumed OTP with a scoped
    // grant. Keep issued_at and sends intact so resend limits remain in force.
    String exchange(User user, String code) {
        verify(user, true, code);
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = HexFormat.of().formatHex(bytes);
        String marker = "setup:" + clock.instant().plusSeconds(300).getEpochSecond();
        int count = db.update("UPDATE public.email_otp SET nonce=?, digest=? WHERE user_id=?",
                marker, digest(user, true, marker, token), user.getId());
        if (count != 1) throw new Rejected();
        return token;
    }

    // The caller holds the same user lock used for issuance and verification.
    void consumeSetup(User user, String token) {
        if (!eligible(user, true) || token == null || !token.matches("[0-9a-f]{64}")) throw new Rejected();
        var valid = db.query("""
                SELECT nonce, digest FROM public.email_otp
                WHERE user_id=? AND nonce LIKE 'setup:%' AND digest IS NOT NULL FOR UPDATE
                """, (rs, row) -> {
                    String marker = rs.getString(1);
                    return clock.instant().getEpochSecond() < Long.parseLong(marker.substring(6))
                            && MessageDigest.isEqual(rs.getString(2).getBytes(StandardCharsets.US_ASCII),
                            digest(user, true, marker, token).getBytes(StandardCharsets.US_ASCII));
                }, user.getId());
        if (valid.isEmpty() || !valid.getFirst()) throw new Rejected();
        revoke(user.getId());
    }

    private String digest(User u, boolean first, String nonce, String code) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String input = String.join("\n", u.getId().toString(), u.getEmail(), u.getPasswordHash(),
                    u.getRole().name(), Boolean.toString(first), nonce, code);
            return HexFormat.of().formatHex(mac.doFinal(input.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.GeneralSecurityException ex) {
            throw new IllegalStateException("OTP unavailable", ex);
        }
    }
}
