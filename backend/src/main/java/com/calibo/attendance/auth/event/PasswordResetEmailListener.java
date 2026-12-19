
package com.calibo.attendance.auth.event;

import com.calibo.attendance.auth.service.PasswordResetEmailService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PasswordResetEmailListener {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    PasswordResetEmailListener.class);

    private final PasswordResetEmailService emailService;

    public PasswordResetEmailListener(
            PasswordResetEmailService emailService) {

        this.emailService = emailService;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT)
    public void handlePasswordResetRequest(
            PasswordResetRequestedEvent event) {

        try {

            emailService.sendPasswordResetEmail(event);

        } catch (RuntimeException exception) {

            // Never log email addresses or reset tokens.
            logger.warn(
                    "Password reset email delivery failed. Error type: {}",
                    exception.getClass().getSimpleName());
        }
    }
}
