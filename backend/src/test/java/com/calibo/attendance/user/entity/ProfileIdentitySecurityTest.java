package com.calibo.attendance.user.entity;

import com.calibo.attendance.common.enums.Role;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ProfileIdentitySecurityTest {

    private User account(Role role) {
        return new User(
                "testuser",
                "test@academy.invalid.local",
                "test-password-hash",
                "Test User",
                null,
                role
        );
    }

    @Test
    void newAccountDoesNotHaveVerifiedEmail() {
        User user = account(Role.LEARNER);

        assertFalse(user.hasVerifiedEmail());
        assertFalse(user.emailLoginEnabled());
    }

    @Test
    void verifiedAdminEmailDoesNotEnableOtpLogin() {
        User user = account(Role.ADMIN);

        user.approveVerifiedProfileEmail();

        assertTrue(user.hasVerifiedEmail());
        assertFalse(user.emailLoginEnabled());
    }

    @Test
    void verifiedTrainerEmailEnablesOtpLogin() {
        User user = account(Role.TRAINER);

        user.approveVerifiedProfileEmail();

        assertTrue(user.hasVerifiedEmail());
        assertTrue(user.emailLoginEnabled());
    }

    @Test
    void verifiedLearnerEmailEnablesOtpLogin() {
        User user = account(Role.LEARNER);

        user.approveVerifiedProfileEmail();

        assertTrue(user.hasVerifiedEmail());
        assertTrue(user.emailLoginEnabled());
    }

    @Test
    void adminCannotUseNormalOtpApprovalMethod() {
        User user = account(Role.ADMIN);

        assertThrows(
                IllegalStateException.class,
                user::approveOtpEmail
        );
    }

    @Test
    void changingEmailClearsPreviousVerification() {
        for (Role role : Role.values()) {
            User user = account(role);

            user.approveVerifiedProfileEmail();

            user.setEmail("new@academy.invalid.local");

            assertFalse(user.hasVerifiedEmail());
            assertFalse(user.emailLoginEnabled());
        }
    }

    @Test
    void unchangedEmailPreservesVerification() {
        User user = account(Role.TRAINER);

        user.approveVerifiedProfileEmail();

        user.setEmail(user.getEmail());

        assertTrue(user.hasVerifiedEmail());
        assertTrue(user.emailLoginEnabled());
    }

    @Test
    void newEmailCanBeApprovedAfterVerification() {
        User user = account(Role.ADMIN);

        user.approveVerifiedProfileEmail();
        user.setEmail("new@academy.invalid.local");

        assertFalse(user.hasVerifiedEmail());

        user.approveVerifiedProfileEmail();

        assertTrue(user.hasVerifiedEmail());
        assertFalse(user.emailLoginEnabled());
    }
}