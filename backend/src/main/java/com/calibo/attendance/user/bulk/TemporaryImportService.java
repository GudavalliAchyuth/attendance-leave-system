package com.calibo.attendance.user.bulk;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.service.PasswordService;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.user.bulk.BulkUserService.Row;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class TemporaryImportService {
    public enum Mode { GENERATED, COMMON, INDIVIDUAL }

    public record Import(String role, List<Row> rows, Mode mode, String commonPassword) {
        @Override public String toString() { return "Import[REDACTED]"; }
    }

    public record Delivery(String username, String temporaryPassword,
                           Instant expiresAt) {
        @Override public String toString() { return "Delivery[REDACTED]"; }
    }

    public record Created(BulkUserService.Result result, List<Delivery> deliveries) {
        @Override public String toString() { return "Created[REDACTED]"; }
    }

    @org.springframework.beans.factory.annotation.Autowired
    private com.calibo.attendance.auth.service.EmailOtp otp;

    private final SecureRandom random = new SecureRandom();
    private final BulkUserService bulk;
    private final UserRepository users;
    private final PasswordService passwords;
    private final AuthorizationService auth;
    private final Clock clock;

    public TemporaryImportService(BulkUserService bulk, UserRepository users,
            PasswordService passwords, AuthorizationService auth, Clock clock) {
        this.bulk = bulk;
        this.users = users;
        this.passwords = passwords;
        this.auth = auth;
        this.clock = clock;
    }

    private String secret() {
        byte[] bytes = new byte[18];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static Mode mode(Import input) {
        return input.mode() == null ? Mode.GENERATED : input.mode();
    }

    private BulkUserService.Request prepare(Import input) {
        auth.requireAdmin();
        auth.requirePermission(Permission.USER_CREATE);
        if (input == null || input.rows() == null || input.rows().isEmpty()
                || input.rows().size() > BulkUserService.MAX_ROWS) {
            throw new BadRequestException("Provide 1 to 50 rows.");
        }
        Mode mode = mode(input);
        if (mode == Mode.COMMON) {
            if (input.commonPassword() == null || input.commonPassword().isBlank()) {
                throw new BadRequestException("Enter a common temporary password.");
            }
            passwords.validateNewPassword(input.commonPassword());
        } else if (input.commonPassword() != null && !input.commonPassword().isEmpty()) {
            throw new BadRequestException("Clear the unused common password.");
        }
        Set<String> used = new HashSet<>();
        List<Row> prepared = new ArrayList<>();
        for (Row row : input.rows()) {
            if (row == null) throw new BadRequestException("Missing account row.");
            if (mode != Mode.INDIVIDUAL && row.password() != null && !row.password().isEmpty()) {
                throw new BadRequestException("Clear unused individual passwords.");
            }
            if (mode == Mode.COMMON && !com.calibo.attendance.auth.service.EmailOtp.usable(row.email())) {
                throw new BadRequestException("Common passwords require real individual email addresses.");
            }
            String password = switch (mode) {
                case GENERATED -> secret();
                case COMMON -> input.commonPassword();
                case INDIVIDUAL -> row.password();
            };
            if (mode == Mode.INDIVIDUAL && password != null && !password.isBlank() && !used.add(password)) {
                throw new BadRequestException("Use distinct passwords or select common mode.");
            }
            prepared.add(new Row(row.username(), row.email(), password, row.fullName(),
                    row.phone(), row.code(), row.additionalInfo(), row.date()));
        }
        return new BulkUserService.Request(input.role(), prepared);
    }

    @Transactional(readOnly = true)
    public BulkUserService.Result preview(Import input) {
        return bulk.preview(prepare(input));
    }

    @Transactional(rollbackFor = Exception.class)
    public Created confirm(Import input) {
        var request = prepare(input);
        if (mode(input) == Mode.COMMON && (otp == null || !otp.ready())) {
            throw new BadRequestException("Configure email OTP before using a common password.");
        }
        var result = bulk.confirm(request);
        if (result.invalid() > 0) return new Created(result, List.of());
        if (result.created() != request.rows().size()) throw new IllegalStateException("Incomplete import.");
        Instant expiry = clock.instant().plus(24, ChronoUnit.HOURS);
        List<Delivery> deliveries = new ArrayList<>();
        for (Row row : request.rows()) {
            User user = users.findByUsernameIgnoreCase(row.username().strip()).orElseThrow();
            user.beginInitialSetup(expiry, mode(input) == Mode.COMMON);
            deliveries.add(new Delivery(user.getUsername(),
                    mode(input) == Mode.GENERATED ? row.password() : null, expiry));
        }
        return new Created(result, List.copyOf(deliveries));
    }

    @Transactional
    public Delivery reissue(long userId) {
        auth.requireAdmin();
        auth.requirePermission(Permission.USER_CREATE);
        User user = users.findByIdForUpdate(userId).orElseThrow(TemporaryImportService::unavailable);
        if (!user.isActive() || !user.requiresInitialChange() || user.getRole() == Role.ADMIN) {
            throw unavailable();
        }
        auth.requirePermission(user.getRole() == Role.LEARNER
                ? Permission.LEARNER_CREATE : Permission.TRAINER_CREATE);
        String replacement = secret();
        Instant expiry = clock.instant().plus(24, ChronoUnit.HOURS);
        user.setPasswordHash(passwords.encode(replacement));
        user.beginInitialSetup(expiry, false);
        return new Delivery(user.getUsername(), replacement, expiry);
    }

    public record Approval(String email, String replacement) {
        @Override public String toString() { return "Approval[redacted]"; }
    }

    @Transactional
    public void approve(long id, Approval input) {
        auth.requireAdmin();
        auth.requirePermission(Permission.USER_CREATE);
        User u = users.findByIdForUpdate(id).orElseThrow(TemporaryImportService::unavailable);
        if (!u.isActive() || (u.getRole() != Role.LEARNER && u.getRole() != Role.TRAINER)) throw unavailable();
        auth.requirePermission(u.getRole() == Role.LEARNER ? Permission.LEARNER_CREATE : Permission.TRAINER_CREATE);
        if (!otp.ready()) throw new BadRequestException("Configure email delivery first.");
        if (input == null || !u.getEmail().equals(input.email()) ||
                !com.calibo.attendance.auth.service.EmailOtp.usable(u.getEmail())) {
            throw new BadRequestException("Check the registered email and refresh the account.");
        }
        if (input.replacement() != null) {
            if (!u.requiresInitialChange() || !u.requiresEmailOtp()) {
                throw new BadRequestException("Only pending shared-password accounts can be renewed.");
            }
            u.setPasswordHash(passwords.encode(input.replacement()));
            u.beginInitialSetup(clock.instant().plus(24, ChronoUnit.HOURS), true);
        } else if (u.requiresInitialChange() && !u.initialPasswordValidAt(clock.instant())) {
            throw new BadRequestException("Temporary password expired. Renew it before first sign-in.");
        }
        otp.revoke(id);
        u.approveOtpEmail();
    }

    private static BadRequestException unavailable() {
        return new BadRequestException("Choose an active account awaiting first sign-in.");
    }
}
