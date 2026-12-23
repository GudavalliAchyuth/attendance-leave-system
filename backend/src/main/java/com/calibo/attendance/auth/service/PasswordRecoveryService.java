package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.dto.ForgotPasswordRequest;
import com.calibo.attendance.auth.dto.ResetPasswordRequest;

import com.calibo.attendance.auth.event.PasswordResetRequestedEvent;

import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.common.exception.UnauthorizedException;

import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Objects;

@Service
public class PasswordRecoveryService {

    private final UserRepository userRepository;

    private final PasswordResetTokenService resetTokenService;

    private final PasswordService passwordService;

    private final TokenRevocationService tokenRevocationService;

    private final ApplicationEventPublisher eventPublisher;

    private BrevoRecovery recovery;
    private EmailOtp otp;

    @org.springframework.beans.factory.annotation.Autowired
    private com.calibo.attendance.auth.security.AuthRateLimiter rateLimiter =
            new com.calibo.attendance.auth.security.AuthRateLimiter(java.time.Clock.systemUTC());

    @org.springframework.beans.factory.annotation.Autowired
    void configureRecovery(BrevoRecovery recovery, EmailOtp otp) {
        this.recovery = recovery;
        this.otp = otp;
    }

    private boolean useBrevo() {
        return recovery != null && recovery.enabled();
    }

    public PasswordRecoveryService(
            UserRepository userRepository,
            PasswordResetTokenService resetTokenService,
            PasswordService passwordService,
            TokenRevocationService tokenRevocationService,
            ApplicationEventPublisher eventPublisher) {

        this.userRepository = userRepository;
        this.resetTokenService = resetTokenService;
        this.passwordService = passwordService;
        this.tokenRevocationService = tokenRevocationService;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void forgotPassword(
            ForgotPasswordRequest request) {

        if (request == null
                || request.email() == null
                || request.email().isBlank()) {

            throw new BadRequestException(
                    "Email address is required");
        }

        String email = request.email()
                .strip()
                .toLowerCase(Locale.ROOT);

        rateLimiter.recoveryAttempt(email);

        if (useBrevo()) {
            recovery.request(email);
            return;
        }

        var existingUser =
                userRepository.findByEmailIgnoreCase(email);

        // Do not reveal whether an account exists.
        if (existingUser.isEmpty()) {
            return;
        }

        Long userId = existingUser.get().getId();

        User user =
                userRepository.findByIdForUpdate(userId)
                        .orElse(null);

        if (user == null || !user.isActive() || user.requiresInitialChange()) {
            return;
        }

        if (!user.getEmail().equalsIgnoreCase(email)) {
            return;
        }

        String recipientEmail = user.getEmail();
        String fullName = user.getFullName();

        var issuedToken =
                resetTokenService.issueToken(userId);

        eventPublisher.publishEvent(
                new PasswordResetRequestedEvent(
                        recipientEmail,
                        fullName,
                        issuedToken.rawToken(),
                        issuedToken.expiresAt()));
    }

    @Transactional
    public void resetPassword(
            ResetPasswordRequest request) {

        if (request == null
                || request.token() == null
                || request.newPassword() == null
                || request.confirmPassword() == null) {

            throw new BadRequestException(
                    "Token and password fields are required");
        }

        if (!Objects.equals(
                request.newPassword(),
                request.confirmPassword())) {

            throw new BadRequestException(
                    "Passwords do not match");
        }

        passwordService.validateNewPassword(
                request.newPassword());

        Long userId =
                resetTokenService.consumeToken(
                        useBrevo() ? recovery.raw(request.token()) : request.token());

        User user =
                userRepository.findByIdForUpdate(userId)
                        .orElseThrow(() ->
                                new UnauthorizedException(
                                        "Invalid or expired reset token"));

        if (useBrevo()) recovery.verify(user, request.token());

        if (!user.isActive() || user.requiresInitialChange()) {

            throw new UnauthorizedException(
                    "Invalid or expired reset token");
        }

        if (passwordService.matches(
                request.newPassword(),
                user.getPasswordHash())) {

            throw new BadRequestException(
                    "New password must differ from the current password");
        }

        String encodedPassword =
                passwordService.encode(
                        request.newPassword());

        user.setPasswordHash(encodedPassword);

        userRepository.saveAndFlush(user);

        if (otp != null) otp.revoke(userId);

        // Revoke existing refresh sessions.
        tokenRevocationService.revokeAllUserTokens(userId);
    }
}
