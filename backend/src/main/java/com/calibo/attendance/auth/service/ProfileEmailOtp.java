package com.calibo.attendance.auth.service;

import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.common.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;

@Service
public class ProfileEmailOtp {
    private final JdbcTemplate db;
    private final OtpMailer mailer;
    private final String key;
    private final SecureRandom random = new SecureRandom();

    public ProfileEmailOtp(JdbcTemplate db, OtpMailer mailer,
            @Value("${EMAIL_OTP_SECRET:}") String key) {
        this.db = db;
        this.mailer = mailer;
        this.key = key;
    }

    public record Delivery(String address, String code) {
        @Override public String toString() { return "[redacted]"; }
    }

    // Caller must hold the account row lock inside a transaction.
    public Delivery issue(User user, String email) {
        if (!ready() || !EmailOtp.usable(email) || email.length() > 255) {
            throw new BadRequestException("Email verification is unavailable or address is invalid");
        }
        String code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        UUID nonce = UUID.randomUUID();
        int count = db.update("""
                INSERT INTO public.profile_email_change AS e
                    (user_id,new_email,security_version,digest,nonce,issued_at,window_start,sends)
                VALUES (?,?,?,?,?,clock_timestamp(),clock_timestamp(),1)
                ON CONFLICT (user_id) DO UPDATE SET
                    new_email=excluded.new_email, security_version=excluded.security_version,
                    digest=excluded.digest, nonce=excluded.nonce, issued_at=clock_timestamp(), attempts=0,
                    window_start=CASE WHEN e.window_start <= clock_timestamp()-interval '1 hour'
                        THEN clock_timestamp() ELSE e.window_start END,
                    sends=CASE WHEN e.window_start <= clock_timestamp()-interval '1 hour'
                        THEN 1 ELSE e.sends+1 END
                WHERE e.issued_at <= clock_timestamp()-interval '60 seconds'
                    AND (e.sends < 5 OR e.window_start <= clock_timestamp()-interval '1 hour')
                """, user.getId(), email, user.getSecurityVersion(), digest(user,email,nonce,code), nonce);
        if (count != 1) throw new BadRequestException("Please wait before requesting another code");
        return new Delivery(email, code);
    }

    // Call only after the issuing transaction commits.
    public void deliver(Delivery delivery) {
        mailer.sendMessage(delivery.address(), "Verify your new Calibo email address",
                "Your email change verification code is " + delivery.code()
                + ". It expires in 5 minutes. Never share this code. If you did not request this change, ignore this email.", null);
    }

    // Caller holds the account lock. Commit failed attempts; do not roll them back.
    // On success, update the account in the same transaction as consumption.
    public boolean verify(User user, String email, String code) {
        if (!ready() || code == null || !code.matches("[0-9]{6}")) return false;
        var matches = db.query("""
                UPDATE public.profile_email_change SET attempts=attempts+1
                WHERE user_id=? AND new_email=? AND security_version=?
                    AND digest IS NOT NULL AND attempts<5
                    AND issued_at > clock_timestamp()-interval '5 minutes'
                RETURNING digest,nonce
                """, (rs,n) -> MessageDigest.isEqual(
                    rs.getString(1).getBytes(StandardCharsets.US_ASCII),
                    digest(user,email,rs.getObject(2,UUID.class),code).getBytes(StandardCharsets.US_ASCII)),
                user.getId(),email,user.getSecurityVersion());
        if (matches.isEmpty() || !matches.getFirst()) return false;
        db.update("UPDATE public.profile_email_change SET digest=NULL WHERE user_id=?",user.getId());
        return true;
    }

    private boolean ready() { return key.length() >= 32 && mailer.ready(); }

    private String digest(User user, String email, UUID nonce, String code) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String input = String.join("\n", "profile-email-change-v1", user.getId().toString(),
                    Long.toString(user.getSecurityVersion()), email, nonce.toString(), code);
            return HexFormat.of().formatHex(mac.doFinal(input.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.GeneralSecurityException ex) {
            throw new IllegalStateException("Email verification unavailable", ex);
        }
    }
}
