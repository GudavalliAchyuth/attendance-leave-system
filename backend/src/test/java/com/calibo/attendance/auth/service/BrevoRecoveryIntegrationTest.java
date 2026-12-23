package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.dto.ForgotPasswordRequest;
import com.calibo.attendance.auth.dto.ResetPasswordRequest;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.UnauthorizedException;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {"PASSWORD_RESET_ORIGIN=https://academy.invalid/",
        "PASSWORD_RESET_ADMIN_EMAIL=", "EMAIL_OTP_SECRET=nonproduction-test-key-for-recovery-only"})
@ActiveProfiles("test")
class BrevoRecoveryIntegrationTest {
    @Autowired BrevoRecovery brevo;
    @Autowired PasswordRecoveryService service;
    @Autowired UserRepository users;
    @Autowired PasswordService passwords;
    @MockitoBean OtpMailer mail;

    private User account(Role role) {
        String name = "qa" + UUID.randomUUID().toString().substring(0, 8);
        return new User(name, name + "@academy.invalid.local", passwords.encode("OldPassword!2026"),
                "Recovery Test", null, role);
    }

    private String capture(String email, boolean async) {
        var link = ArgumentCaptor.forClass(String.class);
        if (async) verify(mail, timeout(10000)).sendReset(eq(email), link.capture());
        else verify(mail).sendReset(eq(email), link.capture());
        String prefix = "https://academy.invalid/reset-password#token=";
        assertTrue(link.getValue().startsWith(prefix));
        return link.getValue().substring(prefix.length());
    }

    private void reset(String value) {
        service.resetPassword(new ResetPasswordRequest(value, "NewPassword!2026", "NewPassword!2026"));
    }

    @Test @Transactional
    void oneLinkPerMinuteAndNoReplay() {
        User u = account(Role.LEARNER);
        u.approveOtpEmail();
        users.saveAndFlush(u);
        brevo.deliver(u.getEmail());
        brevo.deliver(u.getEmail());
        String token = capture(u.getEmail(), false);
        reset(token);
        assertTrue(passwords.matches("NewPassword!2026", users.findById(u.getId()).orElseThrow().getPasswordHash()));
        assertThrows(UnauthorizedException.class, () -> reset(token));
    }

    @Test @Transactional
    void changedApprovedAddressInvalidatesLink() {
        User u = account(Role.TRAINER);
        u.approveOtpEmail();
        users.saveAndFlush(u);
        brevo.deliver(u.getEmail());
        String token = capture(u.getEmail(), false);
        User updated = users.findById(u.getId()).orElseThrow();
        updated.setEmail("changed" + u.getEmail());
        updated.approveOtpEmail();
        users.saveAndFlush(updated);
        assertThrows(UnauthorizedException.class, () -> reset(token));
    }

    @Test @Transactional
    void noRecoveryForIneligibleAccounts() {
        brevo.deliver("nobody@academy.invalid.local");
        User u = account(Role.LEARNER);
        users.saveAndFlush(u);
        brevo.deliver(u.getEmail());
        u.beginInitialSetup(Instant.now().plusSeconds(600), true);
        users.saveAndFlush(u);
        brevo.deliver(u.getEmail());
        User inactive = account(Role.TRAINER);
        inactive.approveOtpEmail();
        inactive.setActive(false);
        users.saveAndFlush(inactive);
        brevo.deliver(inactive.getEmail());
        brevo.deliver(users.saveAndFlush(account(Role.ADMIN)).getEmail());
        verify(mail, never()).sendReset(anyString(), anyString());
    }

    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;

    @Test
    void deliveryCommitsBeforeSendingAndTamperingRollsBack() {
        assertEquals("attendance_test_db", jdbc.queryForObject("select current_database()", String.class));
        when(mail.ready()).thenReturn(true);
        User u = account(Role.TRAINER);
        u.approveOtpEmail();
        users.saveAndFlush(u);
        try {
            service.forgotPassword(new ForgotPasswordRequest(u.getEmail()));
            String token = capture(u.getEmail(), true);
            String bad = token.substring(0,44) + (token.charAt(44)=='A' ? "B" : "A") + token.substring(45);
            assertThrows(UnauthorizedException.class, () -> reset(bad));
            reset(token);
            assertThrows(UnauthorizedException.class, () -> reset(token));
        } finally {
            jdbc.update("delete from public.password_reset_tokens where user_id=?", u.getId());
            users.deleteById(u.getId());
        }
    }

    @Test
    void onlyHttpsOrigin() {
        for (String url : new String[]{"http://academy.invalid", "https://user@academy.invalid",
                "https://academy.invalid/reset", "https://academy.invalid?redirect=bad"}) {
            assertThrows(IllegalArgumentException.class, () -> BrevoRecovery.validate(url));
        }
    }
    @Test
@Transactional
void verifiedAdminCanRecoverPassword() {

    User user = account(Role.ADMIN);

    user.approveVerifiedProfileEmail();

    users.saveAndFlush(user);

    assertTrue(user.hasVerifiedEmail());
    assertFalse(user.emailLoginEnabled());

    brevo.deliver(user.getEmail());

    String token = capture(user.getEmail(), false);

    reset(token);

    User updated = users.findById(user.getId())
            .orElseThrow();

    assertTrue(passwords.matches(
            "NewPassword!2026",
            updated.getPasswordHash()
    ));
}

@Test
@Transactional
void changedAdminEmailRequiresNewVerification() {

    User user = account(Role.ADMIN);

    user.approveVerifiedProfileEmail();

    users.saveAndFlush(user);

    user.setEmail("changed" + user.getEmail());

    users.saveAndFlush(user);

    assertFalse(user.hasVerifiedEmail());

    brevo.deliver(user.getEmail());

    verify(mail, never()).sendReset(
            anyString(),
            anyString()
    );
}

@Test
@Transactional
void adminEmailChangeInvalidatesPreviousResetLink() {

    User user = account(Role.ADMIN);

    user.approveVerifiedProfileEmail();

    users.saveAndFlush(user);

    brevo.deliver(user.getEmail());

    String token = capture(user.getEmail(), false);

    user.setEmail("changed" + user.getEmail());

    user.approveVerifiedProfileEmail();

    users.saveAndFlush(user);

    assertThrows(
            UnauthorizedException.class,
            () -> reset(token)
    );
}
}
