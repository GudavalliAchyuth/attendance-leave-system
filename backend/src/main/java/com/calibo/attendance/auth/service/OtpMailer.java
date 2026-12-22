package com.calibo.attendance.auth.service;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class OtpMailer {
    private final String key;
    private final String sender;
    private final JsonMapper json = JsonMapper.builder().build();
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    public OtpMailer(@Value("${BREVO_API_KEY:}") String key, @Value("${OTP_FROM_EMAIL:}") String sender) {
        this.key = key;
        this.sender = sender;
    }

    public boolean ready() { return !key.isBlank() && EmailOtp.usable(sender); }

    public void send(String email, String code, boolean first) {
        String action = first ? "set your first password" : "sign in";
        String text = "Use " + code + " to " + action + " at Calibo AI Academy. It expires in 5 minutes. "
                + "Never share this code. If you did not request it, ignore this email.";
        sendMessage(email, "Calibo AI Academy verification", text, null);
    }

    public void sendReset(String email, String link) {
        sendMessage(email, "Reset your Calibo AI Academy password",
                "Open this link to choose a new password for the Attendance and Leave Tracking System:\n\n"
                + link + "\n\nUse the latest link within 15 minutes. It works once. Never share it. "
                + "If you did not request this, ignore this email. Your password has not changed.", resetHtml(link));
    }

    static String resetHtml(String link) {
        String href = link.replace("&", "&amp;").replace("\"", "&quot;")
                .replace("<", "&lt;").replace(">", "&gt;");
        return """
                <!doctype html>
                <html lang="en"><body style="margin:0;background:#eef3f8;color:#122042;font:16px/1.55 Arial,sans-serif">
                <div style="max-width:480px;margin:24px auto;background:white;border-top:5px solid #0d9488;padding:28px">
                <strong style="color:#08786e">Calibo AI Academy</strong>
                <div style="color:#526078;font-size:13px">Attendance and Leave Tracking System</div>
                <h1 style="font-size:24px;margin:24px 0 8px">Reset your password</h1>
                <p>Choose a new password for your account. This button works once and expires in 15 minutes.</p>
                <table role="presentation" cellspacing="0" cellpadding="0" style="margin:24px 0"><tr>
                <td bgcolor="#08786e" style="border-radius:8px;mso-padding-alt:14px 26px">
                <a href="%s" style="display:inline-block;padding:14px 26px;color:white;text-decoration:none;font-weight:bold">Reset password</a>
                </td></tr></table>
                <p style="font-size:14px">If you requested more than one email, use the newest one.</p>
                <p style="border-top:1px solid #dbe4eb;padding-top:16px;color:#526078;font-size:13px">
                Never share this email. If you didn’t request a reset, you can ignore it. Your password hasn’t changed.</p>
                </div></body></html>
                """.formatted(href);
    }

    void sendMessage(String email, String subject, String text, String html) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sender", Map.of("email", sender, "name", "Calibo AI Academy"));
        payload.put("to", List.of(Map.of("email", email)));
        payload.put("subject", subject);
        payload.put("textContent", text);
        if (html != null) payload.put("htmlContent", html);
        String body = json.writeValueAsString(payload);
        var request = HttpRequest.newBuilder(URI.create("https://api.brevo.com/v3/smtp/email"))
                .timeout(Duration.ofSeconds(10)).header("api-key", key)
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();
        try {
            int status = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (status / 100 != 2) throw new IllegalStateException("Mail provider rejected request");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Mail delivery interrupted", ex);
        } catch (java.io.IOException ex) {
            throw new IllegalStateException("Mail delivery unavailable");
        }
    }
}
