
package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;

import com.calibo.attendance.auth.dto.ChangePasswordRequest;

import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.common.exception.UnauthorizedException;

import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
public class ChangePasswordService {

    private final UserRepository userRepository;

    private final AuthorizationService authorizationService;

    private final PasswordService passwordService;

    private final PasswordResetTokenService resetTokenService;

    private final TokenRevocationService tokenRevocationService;

    public ChangePasswordService(
            UserRepository userRepository,
            AuthorizationService authorizationService,
            PasswordService passwordService,
            PasswordResetTokenService resetTokenService,
            TokenRevocationService tokenRevocationService) {

        this.userRepository = userRepository;
        this.authorizationService = authorizationService;
        this.passwordService = passwordService;
        this.resetTokenService = resetTokenService;
        this.tokenRevocationService = tokenRevocationService;
    }

    @Transactional
    public void changePassword(
            ChangePasswordRequest request) {

        authorizationService.requirePermission(
                Permission.PASSWORD_CHANGE_OWN);

        validateRequest(request);

        Long userId = authorizationService
                .getCurrentUser()
                .userId();

        User user =
                userRepository.findByIdForUpdate(userId)
                        .orElseThrow(UnauthorizedException::new);

        if (!user.isActive()) {

            throw new UnauthorizedException(
                    "Account is inactive");
        }

        if (!passwordService.matches(
                request.currentPassword(),
                user.getPasswordHash())) {

            throw new BadRequestException(
                    "Current password is incorrect");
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

        // Invalidate outstanding password reset links.
        resetTokenService.invalidateUnusedTokens(userId);

        // Revoke existing refresh sessions.
        tokenRevocationService.revokeAllUserTokens(userId);
    }

    private void validateRequest(
            ChangePasswordRequest request) {

        if (request == null
                || request.currentPassword() == null
                || request.currentPassword().isBlank()
                || request.newPassword() == null
                || request.confirmPassword() == null) {

            throw new BadRequestException(
                    "All password fields are required");
        }

        if (!Objects.equals(
                request.newPassword(),
                request.confirmPassword())) {

            throw new BadRequestException(
                    "Passwords do not match");
        }

        passwordService.validateNewPassword(
                request.newPassword());
    }
}
