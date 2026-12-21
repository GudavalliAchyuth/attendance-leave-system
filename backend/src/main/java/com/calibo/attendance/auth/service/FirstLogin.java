package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.dto.LoginRequest;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.common.exception.UnauthorizedException;
import com.calibo.attendance.user.entity.User;
import java.time.Instant;

public final class FirstLogin {
    private FirstLogin() {}

    public static final class Required extends RuntimeException {
        public final boolean codeRequired;
        public final String maskedEmail;
        Required(boolean codeRequired, String email) {
            super("Personal password required");
            this.codeRequired = codeRequired;
            int at = email == null ? -1 : email.lastIndexOf('@');
            this.maskedEmail = codeRequired && at > 0
                    ? email.substring(0, Math.min(2, at - 1)) + "***" + email.substring(at)
                    : "";
        }
    }

    // Called only after authentication, inside the locked login transaction.
    static void complete(User user, LoginRequest input, PasswordService passwords, Instant now, EmailOtp otp) {
        if (!user.initialPasswordValidAt(now)) {
            throw new UnauthorizedException("Invalid or expired sign-in details");
        }
        boolean shared = user.requiresEmailOtp();
        if (input.newPassword() == null) throw new Required(shared, user.getEmail());
        if (shared) {
            if (input.emailOtp() != null) throw new EmailOtp.Rejected();
            otp.consumeSetup(user, input.setupToken());
        } else if (input.emailOtp() != null || input.setupToken() != null) {
            throw new UnauthorizedException("Invalid or expired sign-in details");
        }
        String replacement = input.newPassword();
        if (replacement.equals(input.password())) {
            throw new BadRequestException("Choose a different personal password.");
        }
        user.finishInitialSetup(passwords.encode(replacement));
    }
}
