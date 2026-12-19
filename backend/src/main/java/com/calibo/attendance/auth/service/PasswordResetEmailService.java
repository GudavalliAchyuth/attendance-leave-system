
package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.event.PasswordResetRequestedEvent;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Clock;

@Service
public class PasswordResetEmailService {

    private final JavaMailSender mailSender;

    private final String senderEmail;
    private final String frontendUrl;
    private final boolean emailEnabled;
    private final Clock clock;

    public PasswordResetEmailService(

            JavaMailSender mailSender,

            @Value("${MAIL_FROM:${MAIL_USERNAME:}}")
            String senderEmail,

            @Value("${FRONTEND_URL:http://localhost:5173}")
            String frontendUrl,

            @Value("${MAIL_ENABLED:false}")
            boolean emailEnabled,

            Clock clock) {

        this.mailSender = mailSender;
        this.senderEmail = senderEmail;
        this.frontendUrl = frontendUrl;
        this.emailEnabled = emailEnabled;
        this.clock = clock;
    }

    public void sendPasswordResetEmail(
            PasswordResetRequestedEvent event) {

        if (!emailEnabled) {
            return;
        }

        if (!event.expiresAt().isAfter(clock.instant())) {
            return;
        }

        if (senderEmail.isBlank()) {

            throw new IllegalStateException(
                    "Email sender is not configured");
        }

        String resetLink =
                UriComponentsBuilder
                        .fromUriString(frontendUrl)
                        .pathSegment("reset-password")
                        .queryParam(
                                "token",
                                event.rawToken())
                        .build()
                        .encode()
                        .toUriString();

        String emailBody = """
                Hello %s,

                We received a request to reset your password
                for the Calibo AI Academy Attendance and
                Leave Tracking System.

                To reset your password, open the following link:

                %s

                This link is valid for 15 minutes and can
                only be used once.

                If you did not request a password reset,
                you can safely ignore this email.

                Never share this link with anyone.

                Regards,
                Calibo AI Academy
                Attendance and Leave Tracking System
                """.formatted(
                        event.fullName(),
                        resetLink);

        SimpleMailMessage message =
                new SimpleMailMessage();

        message.setFrom(senderEmail);
        message.setTo(event.email());

        message.setSubject(
                "Calibo AI Academy - Password Reset");

        message.setText(emailBody);

        mailSender.send(message);
    }
}
