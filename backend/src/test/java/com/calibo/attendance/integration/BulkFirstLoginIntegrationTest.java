package com.calibo.attendance.integration;

import com.calibo.attendance.auth.dto.LoginRequest;
import com.calibo.attendance.auth.security.CustomJwtAuthenticationConverter;
import com.calibo.attendance.auth.security.CustomUserDetails;
import com.calibo.attendance.auth.service.*;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.user.bulk.BulkUserService;
import com.calibo.attendance.user.bulk.TemporaryImportService;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties="EMAIL_OTP_SECRET=nonproduction-test-key-for-email-otp-only")
@ActiveProfiles("test")
@Transactional
class BulkFirstLoginIntegrationTest {
    @Autowired EntityManager em;
    @Autowired UserRepository users;
    @Autowired JwtService jwt;
    @Autowired JwtDecoder decoder;
    @Autowired CustomJwtAuthenticationConverter converter;
    @Autowired PasswordService passwords;
    @Autowired TemporaryImportService imports;
    @Autowired AuthService login;
    @Autowired EmailOtp otp;
    @org.springframework.test.context.bean.override.mockito.MockitoBean OtpMailer mailer;

    @org.junit.jupiter.api.BeforeEach void mockDelivery() {
        org.mockito.Mockito.when(mailer.ready()).thenReturn(true);
    }

    private String send(String identifier, boolean first) {
        org.mockito.Mockito.clearInvocations(mailer);
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(otp, "send", identifier, first);
        var code = org.mockito.ArgumentCaptor.forClass(String.class);
        org.mockito.Mockito.verify(mailer).send(org.mockito.ArgumentMatchers.anyString(), code.capture(),
                org.mockito.ArgumentMatchers.eq(first));
        assertTrue(code.getValue().matches("[0-9]{6}"));
        return code.getValue();
    }

    @AfterEach void clear() { SecurityContextHolder.clearContext(); }

    private TemporaryImportService.Created create(String role) {
        assertEquals("attendance_test_db", em.createNativeQuery("SELECT current_database()").getSingleResult());
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        User admin = new User("admin" + suffix, "admin" + suffix + "@example.com",
                passwords.encode("TestOwner!234567"), "Test Admin", null, Role.ADMIN);
        em.persist(admin);
        em.flush();
        assertFalse(admin.requiresInitialChange());
        var token = jwt.generateAccessToken(new CustomUserDetails(admin));
        SecurityContextHolder.getContext().setAuthentication(converter.convert(decoder.decode(token)));
        var rows = List.of("a", "b").stream().map(prefix -> {
            String id = prefix + suffix;
            return new BulkUserService.Row(id, id + "@school.invalid.local", "", "Demo Person", "",
                    "DEMO" + id.toUpperCase(java.util.Locale.ROOT), "Demo", "2025-01-01");
        }).toList();
        var request = new TemporaryImportService.Import(role, rows,
                TemporaryImportService.Mode.COMMON, "TemporaryExample!789");
        assertEquals(2, imports.preview(request).valid());
        assertFalse(users.existsByUsernameIgnoreCase(rows.getFirst().username()));
        var created = imports.confirm(request);
        assertEquals(2, created.result().created());
        em.flush();
        em.clear();
        SecurityContextHolder.clearContext();
        return created;
    }

    @Test void expiredCodeAndAddressChangeAreDenied() {
        var row = create("LEARNER").deliveries().getFirst();
        String code = send(row.username(), true);
        User u = users.findByUsernameIgnoreCase(row.username()).orElseThrow();
        em.createNativeQuery("update email_otp set issued_at=now()-interval '6 minutes' where user_id=:id")
                .setParameter("id", u.getId()).executeUpdate();
        assertThrows(EmailOtp.Rejected.class, () -> login.login(
                new LoginRequest(row.username(), "TemporaryExample!789", "PrivateForTest!234", code)));
        u.setEmail("different@school.invalid.local");
        assertFalse(u.emailLoginEnabled());
    }

    @Test void learnerMustChangeBeforeTokens() {
        var row = create("LEARNER").deliveries().getFirst();
        assertThrows(FirstLogin.Required.class, () -> login.login(
                new LoginRequest(row.username(), "TemporaryExample!789")));
    }

    @Test void trainerCanActivateOnceAndSignInNormally() {
        var accounts = create("TRAINER").deliveries();
        var row = accounts.getFirst();
        String code = send(row.username(), true);
        String email = row.username() + "@school.invalid.local";
        assertThrows(EmailOtp.Rejected.class, () -> login.emailLogin(email, code));
        assertNotNull(login.login(new LoginRequest(row.username(), "TemporaryExample!789",
                "PrivateForTest!234", code)).refreshToken());
        em.flush();
        em.clear();
        var activated = users.findByUsernameIgnoreCase(row.username()).orElseThrow();
        assertFalse(activated.requiresInitialChange());
        assertFalse(activated.requiresEmailOtp());
        assertFalse(passwords.matches("TemporaryExample!789", activated.getPasswordHash()));
        assertTrue(users.findByUsernameIgnoreCase(accounts.getLast().username())
                .orElseThrow().requiresInitialChange());
        assertNotNull(login.login(new LoginRequest(row.username(), "PrivateForTest!234")).response());
    }

    @Test void returningLearnerOtpIsSingleUse() {
        var row = create("LEARNER").deliveries().getFirst();
        var email = row.username() + "@school.invalid.local";
        String code = send(row.username(), true);
        login.login(new LoginRequest(row.username(), "TemporaryExample!789", "PrivateForTest!234", code));
        em.flush();
        em.clear();
        em.createNativeQuery("update email_otp set issued_at=now()-interval '61 seconds' where user_id in "
                + "(select id from users where email=:email)").setParameter("email",email).executeUpdate();
        String next = send(email, false);
        assertNotNull(login.emailLogin(email, next).refreshToken());
        assertThrows(EmailOtp.Rejected.class, () -> login.emailLogin(email, next));
    }

    @Test void wrongAttemptsAndCooldown() {
        var row = create("TRAINER").deliveries().getFirst();
        String code = send(row.username(), true);
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(otp, "send", row.username(), true);
        org.mockito.Mockito.verify(mailer, org.mockito.Mockito.times(1)).send(
                org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.eq(true));
        String wrong = code.equals("000000") ? "111111" : "000000";
        for (int i=0;i<5;i++) {
            assertThrows(EmailOtp.Rejected.class, () -> login.login(
                    new LoginRequest(row.username(), "TemporaryExample!789", "PrivateForTest!234", wrong)));
        }
        assertThrows(EmailOtp.Rejected.class, () -> login.login(
                new LoginRequest(row.username(), "TemporaryExample!789", "PrivateForTest!234", code)));
    }
}
