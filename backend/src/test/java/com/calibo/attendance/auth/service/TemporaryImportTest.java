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
    private final User user = new User("sample", "sample@school.invalid.local", "unused",
            "Demo Account", null, Role.LEARNER);
    private final EmailOtp otp = mock(EmailOtp.class);

    @org.junit.jupiter.api.BeforeEach void setup() {
        when(otp.ready()).thenReturn(true);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "otp", otp);
    }

    private final String temporary = "Example!ForTests123";
    private final String personal = "Different!ForTests456";

    private TemporaryImportService.Import request(Mode mode) {
        var row = new BulkUserService.Row("sample", "sample@school.invalid.local",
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

        assertFalse(delivery.toString().contains(delivery.temporaryPassword()));
        assertEquals(now.plusSeconds(86400), delivery.expiresAt());
        assertTrue(user.requiresInitialChange());
    }

    @Test void sharedNeedsSetupTokenAndNewPassword() {
        var delivery = issue(Mode.COMMON);
        assertNull(delivery.temporaryPassword());
        assertTrue(user.emailLoginEnabled());
        var challenge = assertThrows(FirstLogin.Required.class, () -> FirstLogin.complete(
                user, new LoginRequest("sample", temporary), passwords, now, otp));
        assertTrue(challenge.codeRequired);
        assertEquals("sa***@school.invalid.local", challenge.maskedEmail);
        assertThrows(EmailOtp.Rejected.class, () -> FirstLogin.complete(user,
                new LoginRequest("sample", temporary, personal, "000000"), passwords, now, otp));
        assertThrows(BadRequestException.class, () -> FirstLogin.complete(user,
                new LoginRequest("sample", temporary, temporary, null, "test-grant"), passwords, now, otp));
        assertTrue(user.requiresInitialChange());
        var input = new LoginRequest("sample", temporary, personal, null, "test-grant");
        FirstLogin.complete(user, input, passwords, now, otp);
        verify(otp, times(2)).consumeSetup(user, "test-grant");
        assertFalse(user.requiresInitialChange());
        assertFalse(user.requiresEmailOtp());
        assertTrue(passwords.matches(personal, user.getPasswordHash()));
        assertFalse(passwords.matches(temporary, user.getPasswordHash()));
        assertThrows(UnauthorizedException.class, () -> FirstLogin.complete(user, input, passwords, now, otp));
    }

    @Test void individualExpiresAtBoundaryAndRejectsWeakReplacement() {
        var delivery = issue(Mode.INDIVIDUAL);
        assertNull(delivery.temporaryPassword());
        assertFalse(user.requiresEmailOtp());
        assertThrows(BadRequestException.class, () -> FirstLogin.complete(user,
                new LoginRequest("sample", temporary, "abc", null), passwords, now, otp));
        assertThrows(UnauthorizedException.class, () -> FirstLogin.complete(user,
                new LoginRequest("sample", temporary, personal, null), passwords, delivery.expiresAt(), otp));
    }

    @Test void recoveryRestrictedToPendingAccounts() {
        when(users.findByIdForUpdate(7L)).thenReturn(Optional.of(user));
        assertThrows(BadRequestException.class, () -> service.reissue(7L));
        issue(Mode.COMMON);
        var reset = service.reissue(7L);
        assertFalse(user.requiresEmailOtp());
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

    @Test void sharedModeFailsClosed() {
        assertFalse(EmailOtp.usable("a@example.com"));
        when(otp.ready()).thenReturn(false);
        assertThrows(BadRequestException.class, () -> service.confirm(request(Mode.COMMON)));
        verifyNoInteractions(users, bulk);
    }

    @Test void nonAdminRejectedBeforeImport() {
        doThrow(new IllegalStateException()).when(auth).requireAdmin();
        assertThrows(IllegalStateException.class, () -> service.confirm(request(Mode.COMMON)));
        verifyNoInteractions(users, bulk);
    }
}
