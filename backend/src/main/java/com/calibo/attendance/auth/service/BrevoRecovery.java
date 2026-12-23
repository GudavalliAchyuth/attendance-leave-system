package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.repository.PasswordResetTokenRepository;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.UnauthorizedException;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import jakarta.annotation.PreDestroy;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.concurrent.*;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class BrevoRecovery {

    private final ThreadPoolExecutor queue =
            new ThreadPoolExecutor(
                    2,
                    2,
                    30,
                    TimeUnit.SECONDS,
                    new ArrayBlockingQueue<>(24),
                    Thread.ofPlatform().daemon().factory()
            );

    private final UserRepository users;
    private final PasswordResetTokenRepository records;
    private final PasswordResetTokenService tokens;
    private final TransactionTemplate tx;
    private final OtpMailer mail;
    private final Clock clock;
    private final String origin;
    private final String secret;
    private final String adminEmail;

    public BrevoRecovery(
            UserRepository users,
            PasswordResetTokenRepository records,
            PasswordResetTokenService tokens,
            TransactionTemplate tx,
            OtpMailer mail,
            Clock clock,
            @Value("${PASSWORD_RESET_ORIGIN:}") String origin,
            @Value("${EMAIL_OTP_SECRET:}") String secret,
            @Value("${PASSWORD_RESET_ADMIN_EMAIL:}") String adminEmail) {

        this.users = users;
        this.records = records;
        this.tokens = tokens;
        this.tx = tx;
        this.mail = mail;
        this.clock = clock;
        this.origin = validate(origin.strip());
        this.secret = secret;
        this.adminEmail = adminEmail.strip();

        if (enabled() && secret.length() < 32) {
            throw new IllegalStateException(
                    "Check EMAIL_OTP_SECRET for recovery"
            );
        }
    }

    static String validate(String value) {

        if (value.isEmpty()) {
            return "";
        }

        URI uri = URI.create(value);

        if (!"https".equals(uri.getScheme())
                || uri.getHost() == null
                || uri.getUserInfo() != null
                || uri.getRawQuery() != null
                || uri.getRawFragment() != null
                || !uri.getRawPath().matches("/?")) {

            throw new IllegalArgumentException(
                    "PASSWORD_RESET_ORIGIN must be an HTTPS origin"
            );
        }

        return "https://" + uri.getRawAuthority();
    }

    boolean enabled() {
        return !origin.isEmpty();
    }

    // Check whether the account can receive password reset links.
    private boolean eligible(User user) {

        if (user == null
                || !user.isActive()
                || user.requiresInitialChange()
                || !EmailOtp.usable(user.getEmail())) {

            return false;
        }

        // Support verified admin emails and existing configured emails.
        if (user.getRole() == Role.ADMIN) {

            return user.hasVerifiedEmail()
                    || adminEmail.equalsIgnoreCase(user.getEmail());
        }

        return user.emailLoginEnabled();
    }

    @PreDestroy
    void stop() {
        queue.shutdownNow();
    }

    void request(String email) {

        if (!enabled() || !mail.ready()) {

            LoggerFactory.getLogger(BrevoRecovery.class)
                    .warn("Check Brevo key and sender for recovery");

            return;
        }

        try {

            queue.execute(() -> {

                try {
                    deliver(email);

                } catch (RuntimeException ex) {

                    LoggerFactory.getLogger(BrevoRecovery.class)
                            .warn("Password reset delivery failed");
                }
            });

        } catch (RejectedExecutionException ex) {

            LoggerFactory.getLogger(BrevoRecovery.class)
                    .warn("Password reset queue full");
        }
    }

    private record Delivery(
            String email,
            String link,
            Instant expiry) {

        @Override
        public String toString() {
            return "Delivery[redacted]";
        }
    }

    void deliver(String email) {

        if (!enabled()) {
            return;
        }

        Delivery delivery = tx.execute(status -> {

            User user = users.lockByEmail(email).orElse(null);

            if (!eligible(user)
                    || records.existsByUser_IdAndCreatedAtAfter(
                            user.getId(),
                            clock.instant().minusSeconds(60))) {

                return null;
            }

            var issued = tokens.issueToken(user.getId());

            String link = origin
                    + "/reset-password#token="
                    + issued.rawToken()
                    + "."
                    + binding(user, issued.rawToken());

            return new Delivery(
                    user.getEmail(),
                    link,
                    issued.expiresAt()
            );
        });

        // Send the email after the database transaction commits.
        if (delivery != null
                && delivery.expiry().isAfter(clock.instant())) {

            mail.sendReset(
                    delivery.email(),
                    delivery.link()
            );
        }
    }

    String raw(String value) {

        if (!value.matches(
                "[A-Za-z0-9_-]{43}\\.[A-Za-z0-9_-]{43}")) {

            throw invalid();
        }

        return value.substring(0, 43);
    }

    void verify(User user, String value) {

        String expected = binding(user, raw(value));

        if (!eligible(user)
                || !MessageDigest.isEqual(
                        expected.getBytes(StandardCharsets.US_ASCII),
                        value.substring(44)
                                .getBytes(StandardCharsets.US_ASCII))) {

            throw invalid();
        }
    }

    private UnauthorizedException invalid() {

        return new UnauthorizedException(
                "Invalid or expired password reset link"
        );
    }

    // Changing the approved address or password
    // invalidates outstanding reset links.
    private String binding(User user, String raw) {

        try {

            Mac mac = Mac.getInstance("HmacSHA256");

            mac.init(
                    new SecretKeySpec(
                            secret.getBytes(StandardCharsets.UTF_8),
                            "HmacSHA256"
                    )
            );

            String data = String.join(
                    "\n",
                    "calibo:password-reset:v1",
                    raw,
                    user.getId().toString(),
                    user.getRole().name(),
                    user.getEmail(),
                    user.getPasswordHash()
            );

            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(
                            mac.doFinal(
                                    data.getBytes(StandardCharsets.UTF_8)
                            )
                    );

        } catch (GeneralSecurityException ex) {

            throw new IllegalStateException(
                    "Password recovery unavailable"
            );
        }
    }
}