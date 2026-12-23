package com.calibo.attendance.user.service;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.security.AuthRateLimiter;

import com.calibo.attendance.auth.service.EmailOtp;
import com.calibo.attendance.auth.service.PasswordService;
import com.calibo.attendance.auth.service.ProfileEmailOtp;
import com.calibo.attendance.auth.service.PasswordResetTokenService;
import com.calibo.attendance.auth.service.TokenRevocationService;

import com.calibo.attendance.chatbot.activity.ActivityTrackingService;
import com.calibo.attendance.chatbot.activity.ActivityEventType;
import com.calibo.attendance.chatbot.activity.ActivityModule;

import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.common.exception.DuplicateResourceException;
import com.calibo.attendance.common.exception.UnauthorizedException;

import com.calibo.attendance.user.dto.ProfileEmailChangeRequest;
import com.calibo.attendance.user.dto.ProfileEmailVerifyRequest;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class ProfileEmailChangeService {

    private final UserRepository users;
    private final AuthorizationService auth;
    private final PasswordService passwords;
    private final AuthRateLimiter limiter;
    private final ProfileEmailOtp challenge;
    private final EmailOtp loginOtp;
    private final PasswordResetTokenService resets;
    private final TokenRevocationService tokens;
    private final ActivityTrackingService activity;
    private final TransactionTemplate tx;

    public ProfileEmailChangeService(
            UserRepository users,
            AuthorizationService auth,
            PasswordService passwords,
            AuthRateLimiter limiter,
            ProfileEmailOtp challenge,
            EmailOtp loginOtp,
            PasswordResetTokenService resets,
            TokenRevocationService tokens,
            ActivityTrackingService activity,
            TransactionTemplate tx) {

        this.users = users;
        this.auth = auth;
        this.passwords = passwords;
        this.limiter = limiter;
        this.challenge = challenge;
        this.loginOtp = loginOtp;
        this.resets = resets;
        this.tokens = tokens;
        this.activity = activity;
        this.tx = tx;
    }

    // Get the authenticated account owner.
    private Long owner() {

        auth.requirePermission(
                Permission.PROFILE_UPDATE_OWN
        );

        return auth.getCurrentUser().userId();
    }

    // Lock the account during sensitive modifications.
    private User locked(Long id) {

        return users.findByIdForUpdate(id)
                .filter(User::isActive)
                .orElseThrow(() ->
                        new UnauthorizedException(
                                "Authentication is required"
                        )
                );
    }

    // Validate the new email address.
    private String address(User user, String raw) {

        String email = raw.strip()
                .toLowerCase(Locale.ROOT);

        if (user.requiresInitialChange()
                || !EmailOtp.usable(email)
                || email.equalsIgnoreCase(user.getEmail())) {

            throw new BadRequestException(
                    "Choose a valid different email address"
            );
        }

        // Prevent conflicts with existing usernames and emails.
        if (users.existsByEmailIgnoreCaseAndIdNot(
                    email, user.getId())
                || users.existsByUsernameIgnoreCaseAndIdNot(
                    email, user.getId())) {

            throw new DuplicateResourceException(
                    "Email address is unavailable"
            );
        }

        return email;
    }

    // Confirm the password and send an OTP to the new email.
    public void request(ProfileEmailChangeRequest request) {

        Long id = owner();

        var delivery = tx.execute(status -> {

            User user = locked(id);

            String key = "profile-identity:" + id;

            limiter.passwordAttempt(key);

            if (!passwords.matches(
                    request.currentPassword(),
                    user.getPasswordHash())) {

                throw new BadRequestException(
                        "Current password is incorrect"
                );
            }

            limiter.passwordSucceeded(key);

            String email = address(
                    user,
                    request.email()
            );

            return challenge.issue(user, email);
        });

        // Send the OTP after the transaction commits.
        try {

            challenge.deliver(delivery);

        } catch (IllegalStateException ex) {

            throw new BadRequestException(
                    "Email delivery unavailable. Please try again later."
            );
        }
    }

    // Verify the OTP and update the account email.
    public void verify(ProfileEmailVerifyRequest request) {

        Long id = owner();

        Boolean verified = tx.execute(status -> {

            User user = locked(id);

            String email = address(
                    user,
                    request.email()
            );

            if (!challenge.verify(
                    user,
                    email,
                    request.code())) {

                return false;
            }

            // Save the newly verified email.
            user.setEmail(email);

            user.approveVerifiedProfileEmail();

            users.saveAndFlush(user);

            // Invalidate previous authentication credentials.
            loginOtp.revoke(id);

            resets.invalidateUnusedTokens(id);

            tokens.revokeAllUserTokens(id);

            // Record the account modification.
            activity.recordForUser(
                    id,
                    id,
                    ActivityEventType.PROFILE_UPDATED,
                    ActivityModule.PROFILE,
                    "USER",
                    id,
                    "Email changed",
                    "The account owner verified a new email address."
            );

            return true;
        });

        // Throw outside the transaction so failed OTP attempts
        // remain recorded in the database.
        if (!Boolean.TRUE.equals(verified)) {

            throw new BadRequestException(
                    "Invalid or expired verification code"
            );
        }
    }
}