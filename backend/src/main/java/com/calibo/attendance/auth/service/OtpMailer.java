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
        sendText(email, "Calibo AI Academy verification", text);
    }

    public void sendReset(String email, String link) {
        sendText(email, "Reset your Calibo AI Academy password",
                "Open this link to choose a new password for the Attendance and Leave Tracking System:\n\n"
                + link + "\n\nUse the latest link within 15 minutes. It works once. Never share it. "
                + "If you did not request this, ignore this email. Your password has not changed.");
    }

    private void sendText(String email, String subject, String text) {
        String body = json.writeValueAsString(Map.of("sender", Map.of("email", sender, "name", "Calibo AI Academy"),
                "to", List.of(Map.of("email", email)), "subject", subject, "textContent", text));
        var request = HttpRequest.newBuilder(URI.create("https://api.brevo.com/v3/smtp/email"))
                .timeout(Duration.ofSeconds(10)).header("api-key", key)
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();
        try {
            int status = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (status / 100 != 2) throw new IllegalStateException("Mail provider rejected request");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (java.io.IOException ex) {
            throw new IllegalStateException("Mail delivery unavailable");
        }
    }
}
