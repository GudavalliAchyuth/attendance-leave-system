
package com.calibo.attendance.user.service;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;
import com.calibo.attendance.auth.dto.ChangePasswordRequest;
import com.calibo.attendance.auth.service.PasswordService;
import com.calibo.attendance.auth.service.TokenRevocationService;
import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.common.exception.UnauthorizedException;
import com.calibo.attendance.user.dto.UpdateProfileRequest;
import com.calibo.attendance.user.dto.UserResponse;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.mapper.UserMapper;
import com.calibo.attendance.user.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class ProfileService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final AuthorizationService authorizationService;
    private final PasswordService passwordService;
    private final TokenRevocationService tokenRevocationService;

    public ProfileService(
            UserRepository userRepository,
            UserMapper userMapper,
            AuthorizationService authorizationService,
            PasswordService passwordService,
            TokenRevocationService tokenRevocationService) {

        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.authorizationService = authorizationService;
        this.passwordService = passwordService;
        this.tokenRevocationService = tokenRevocationService;
    }

    public UserResponse getProfile() {

        authorizationService.requirePermission(
                Permission.PROFILE_READ_OWN
        );

        Long userId = authorizationService
                .getCurrentUser()
                .userId();

        User user = userRepository.findById(userId)
                .filter(User::isActive)
                .orElseThrow(this::unauthorized);

        return userMapper.toResponse(user);
    }

    @Transactional
    public UserResponse updateProfile(
            UpdateProfileRequest request) {

        authorizationService.requirePermission(
                Permission.PROFILE_UPDATE_OWN
        );

        User user = getCurrentUserForUpdate();

        user.setFullName(
                request.fullName().strip()
        );

        String phone = request.phone();

        user.setPhone(
                phone == null || phone.isBlank()
                        ? null
                        : phone.strip()
        );

        return userMapper.toResponse(
                userRepository.saveAndFlush(user)
        );
    }

    @Transactional
    public void changePassword(
            ChangePasswordRequest request) {

        authorizationService.requirePermission(
                Permission.PASSWORD_CHANGE_OWN
        );

        if (!Objects.equals(
                request.newPassword(),
                request.confirmPassword())) {

            throw new BadRequestException(
                    "Passwords do not match"
            );
        }

        passwordService.validateNewPassword(
                request.newPassword()
        );

        User user = getCurrentUserForUpdate();

        if (!passwordService.matches(
                request.currentPassword(),
                user.getPasswordHash())) {

            throw new BadRequestException(
                    "Current password is incorrect"
            );
        }

        if (passwordService.matches(
                request.newPassword(),
                user.getPasswordHash())) {

            throw new BadRequestException(
                    "New password must differ from current password"
            );
        }

        user.setPasswordHash(
                passwordService.encode(
                        request.newPassword()
                )
        );

        Long userId = user.getId();

        userRepository.saveAndFlush(user);

        tokenRevocationService
                .revokeAllUserTokens(userId);
    }

    private User getCurrentUserForUpdate() {

        Long userId = authorizationService
                .getCurrentUser()
                .userId();

        return userRepository.findByIdForUpdate(userId)
                .filter(User::isActive)
                .orElseThrow(this::unauthorized);
    }

    private UnauthorizedException unauthorized() {

        return new UnauthorizedException(
                "Authentication is required"
        );
    }
}
