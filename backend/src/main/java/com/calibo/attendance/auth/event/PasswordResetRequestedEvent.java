
package com.calibo.attendance.auth.event;

import java.time.Instant;

public record PasswordResetRequestedEvent(
        String email,
        String fullName,
        String rawToken,
        Instant expiresAt) {

    @Override
    public String toString() {
        return "PasswordResetRequestedEvent[REDACTED]";
    }
}
