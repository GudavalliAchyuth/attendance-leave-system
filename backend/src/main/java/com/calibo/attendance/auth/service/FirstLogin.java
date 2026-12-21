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
        Required(boolean codeRequired) {
            super("Personal password required");
            this.codeRequired = codeRequired;
        }
    }

    // Called only after authentication, inside the locked login transaction.
    static void complete(User user, LoginRequest input, PasswordService passwords, Instant now) {
        if (!user.initialPasswordValidAt(now)) {
            throw new UnauthorizedException("Invalid or expired sign-in details");
        }
        boolean shared = user.requiresActivationCode();
        if (input.newPassword() == null) throw new Required(shared);
        if (shared && !passwords.matches(input.activationCode(), user.activationDigest())) {
            throw new UnauthorizedException("Invalid or expired sign-in details");
        }
        String replacement = input.newPassword();
        if (replacement.equals(input.password()) || (shared && replacement.equals(input.activationCode()))) {
            throw new BadRequestException("Choose a different personal password.");
        }
        user.finishInitialSetup(passwords.encode(replacement));
    }
}
