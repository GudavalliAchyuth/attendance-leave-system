package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.dto.LoginRequest;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.common.exception.UnauthorizedException;
import com.calibo.attendance.user.bulk.BulkUserService;
import com.calibo.attendance.user.bulk.TemporaryImportService;
import com.calibo.attendance.user.bulk.TemporaryImportService.Mode;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TemporaryImportTest {
    private final Instant now = Instant.parse("2026-12-20T12:00:00Z");
    private final PasswordService passwords = new PasswordService(new BCryptPasswordEncoder(4));
    private final BulkUserService bulk = mock(BulkUserService.class);
    private final UserRepository users = mock(UserRepository.class);
    private final AuthorizationService auth = mock(AuthorizationService.class);
    private final TemporaryImportService service = new TemporaryImportService(
            bulk, users, passwords, auth, Clock.fixed(now, ZoneOffset.UTC));
    private final User user = new User("sample", "sample@example.test", "unused",
            "Demo Account", null, Role.LEARNER);
    private final String temporary = "Example!ForTests123";
    private final String personal = "Different!ForTests456";

    private TemporaryImportService.Import request(Mode mode) {
        var row = new BulkUserService.Row("sample", "sample@example.test",
                mode == Mode.INDIVIDUAL ? temporary : "", "Demo Account", "", "LRN110",
                "", "2026-12-20");
        return new TemporaryImportService.Import("LEARNER", List.of(row), mode,
                mode == Mode.COMMON ? temporary : null);
    }

    private TemporaryImportService.Delivery issue(Mode mode) {
        when(users.findByUsernameIgnoreCase("sample")).thenReturn(Optional.of(user));
        when(bulk.confirm(any())).thenAnswer(call -> {
            BulkUserService.Request input = call.getArgument(0);
            user.setPasswordHash(passwords.encode(input.rows().getFirst().password()));
            return new BulkUserService.Result(1,1,0,1,0,List.of());
        });
        return service.confirm(request(mode)).deliveries().getFirst();
    }

    @Test void generatedByDefault() {
        var delivery = issue(null);
        assertTrue(passwords.matches(delivery.temporaryPassword(), user.getPasswordHash()));
        assertNull(delivery.activationCode());
        assertFalse(delivery.toString().contains(delivery.temporaryPassword()));
        assertEquals(now.plusSeconds(86400), delivery.expiresAt());
        assertTrue(user.requiresInitialChange());
    }

    @Test void sharedNeedsPersonalCodeAndNewPassword() {
        var delivery = issue(Mode.COMMON);
        assertNull(delivery.temporaryPassword());
        assertNotEquals(user.activationDigest(), delivery.activationCode());
        var challenge = assertThrows(FirstLogin.Required.class, () -> FirstLogin.complete(
                user, new LoginRequest("sample", temporary), passwords, now));
        assertTrue(challenge.codeRequired);
        assertThrows(UnauthorizedException.class, () -> FirstLogin.complete(user,
                new LoginRequest("sample", temporary, personal, "wrong"), passwords, now));
        assertThrows(BadRequestException.class, () -> FirstLogin.complete(user,
                new LoginRequest("sample", temporary, temporary, delivery.activationCode()), passwords, now));
        assertTrue(user.requiresInitialChange());
        var input = new LoginRequest("sample", temporary, personal, delivery.activationCode());
        FirstLogin.complete(user, input, passwords, now);
        assertFalse(user.requiresInitialChange());
        assertNull(user.activationDigest());
        assertTrue(passwords.matches(personal, user.getPasswordHash()));
        assertFalse(passwords.matches(temporary, user.getPasswordHash()));
        assertThrows(UnauthorizedException.class, () -> FirstLogin.complete(user, input, passwords, now));
    }

    @Test void individualExpiresAtBoundaryAndRejectsWeakReplacement() {
        var delivery = issue(Mode.INDIVIDUAL);
        assertNull(delivery.temporaryPassword());
        assertFalse(user.requiresActivationCode());
        assertThrows(BadRequestException.class, () -> FirstLogin.complete(user,
                new LoginRequest("sample", temporary, "abc", null), passwords, now));
        assertThrows(UnauthorizedException.class, () -> FirstLogin.complete(user,
                new LoginRequest("sample", temporary, personal, null), passwords, delivery.expiresAt()));
    }

    @Test void recoveryRestrictedToPendingAccounts() {
        when(users.findByIdForUpdate(7L)).thenReturn(Optional.of(user));
        assertThrows(BadRequestException.class, () -> service.reissue(7L));
        issue(Mode.COMMON);
        var reset = service.reissue(7L);
        assertFalse(user.requiresActivationCode());
        assertFalse(passwords.matches(temporary, user.getPasswordHash()));
        assertTrue(passwords.matches(reset.temporaryPassword(), user.getPasswordHash()));
    }

    @Test void invalidRowsDoNotIssueSecrets() {
        when(bulk.confirm(any())).thenReturn(new BulkUserService.Result(1,0,1,0,0,List.of()));
        assertTrue(service.confirm(request(Mode.GENERATED)).deliveries().isEmpty());
        verifyNoInteractions(users);
    }

    @Test void previewDoesNotEnrollAnyone() {
        service.preview(request(Mode.COMMON));
        verify(bulk).preview(any());
        verifyNoInteractions(users);
    }

    @Test void nonAdminRejectedBeforeImport() {
        doThrow(new IllegalStateException()).when(auth).requireAdmin();
        assertThrows(IllegalStateException.class, () -> service.confirm(request(Mode.COMMON)));
        verifyNoInteractions(users, bulk);
    }
}
