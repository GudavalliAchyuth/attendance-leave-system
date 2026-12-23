package com.calibo.attendance.user.service;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.security.AuthRateLimiter;
import com.calibo.attendance.auth.service.EmailOtp;
import com.calibo.attendance.auth.service.PasswordService;
import com.calibo.attendance.auth.service.PasswordResetTokenService;
import com.calibo.attendance.auth.service.TokenRevocationService;
import com.calibo.attendance.chatbot.activity.ActivityTrackingService;
import com.calibo.attendance.chatbot.activity.ActivityEventType;
import com.calibo.attendance.chatbot.activity.ActivityModule;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.common.exception.DuplicateResourceException;
import com.calibo.attendance.common.exception.UnauthorizedException;
import com.calibo.attendance.user.dto.ChangeUsernameRequest;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsernameChangeService {
    private final UserRepository users;
    private final AuthorizationService authorization;
    private final PasswordService passwords;
    private final AuthRateLimiter limiter;
    private final TokenRevocationService tokens;
    private final PasswordResetTokenService resets;
    private final EmailOtp otp;
    private final ActivityTrackingService activity;

    public UsernameChangeService(UserRepository users, AuthorizationService authorization,
            PasswordService passwords, AuthRateLimiter limiter, TokenRevocationService tokens,
            PasswordResetTokenService resets, EmailOtp otp, ActivityTrackingService activity) {
        this.users = users;
        this.authorization = authorization;
        this.passwords = passwords;
        this.limiter = limiter;
        this.tokens = tokens;
        this.resets = resets;
        this.otp = otp;
        this.activity = activity;
    }

    @Transactional
    public void change(ChangeUsernameRequest request) {
        authorization.requirePermission(Permission.PROFILE_UPDATE_OWN);
        Long id = authorization.getCurrentUser().userId();
        User user = users.findByIdForUpdate(id).filter(User::isActive)
                .orElseThrow(() -> new UnauthorizedException("Authentication is required"));
        String key = "profile-identity:" + id;
        limiter.passwordAttempt(key);
        if (!passwords.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        limiter.passwordSucceeded(key);
        String username = request.username().toLowerCase(Locale.ROOT);
        if (username.equalsIgnoreCase(user.getUsername())) {
            throw new BadRequestException("Choose a different username");
        }
        if (users.existsByUsernameIgnoreCaseAndIdNot(username, id)
            || users.existsByEmailIgnoreCaseAndIdNot(username, id)) {
        throw new DuplicateResourceException("Username is unavailable");
        }
        user.setUsername(username);
        users.saveAndFlush(user);
        otp.revoke(id);
        resets.invalidateUnusedTokens(id);
        tokens.revokeAllUserTokens(id);
        activity.recordForUser(id, id, ActivityEventType.PROFILE_UPDATED,
                ActivityModule.PROFILE, "USER", id, "Username changed",
                "The account owner changed their username.");
    }
}
