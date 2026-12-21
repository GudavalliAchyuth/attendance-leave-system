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

@SpringBootTest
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
            return new BulkUserService.Row(id, id + "@example.com", "", "Demo Person", "",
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

    @Test void learnerMustChangeBeforeTokens() {
        var row = create("LEARNER").deliveries().getFirst();
        assertThrows(FirstLogin.Required.class, () -> login.login(
                new LoginRequest(row.username(), "TemporaryExample!789")));
    }

    @Test void trainerCanActivateOnceAndSignInNormally() {
        var accounts = create("TRAINER").deliveries();
        var row = accounts.getFirst();
        assertNotEquals(row.activationCode(), accounts.getLast().activationCode());
        assertNotNull(login.login(new LoginRequest(row.username(), "TemporaryExample!789",
                "PrivateForTest!234", row.activationCode())).refreshToken());
        em.flush();
        em.clear();
        var activated = users.findByUsernameIgnoreCase(row.username()).orElseThrow();
        assertFalse(activated.requiresInitialChange());
        assertNull(activated.activationDigest());
        assertFalse(passwords.matches("TemporaryExample!789", activated.getPasswordHash()));
        assertTrue(users.findByUsernameIgnoreCase(accounts.getLast().username())
                .orElseThrow().requiresInitialChange());
        assertNotNull(login.login(new LoginRequest(row.username(), "PrivateForTest!234")).response());
    }
}
