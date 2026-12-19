
package com.calibo.attendance.auth.authorization.service;

import com.calibo.attendance.auth.authorization.model.AuthenticatedUserContext;
import com.calibo.attendance.auth.authorization.model.Permission;

import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.ForbiddenException;

import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Objects;

@Service
public class AuthorizationService {

    private final CurrentUserService currentUserService;

    public AuthorizationService(
            CurrentUserService currentUserService) {

        this.currentUserService =
                Objects.requireNonNull(currentUserService);
    }

    // =========================================
    // Current authenticated user
    // =========================================

    public AuthenticatedUserContext getCurrentUser() {

        return currentUserService.getCurrentUser();
    }

    // =========================================
    // Role checks
    // =========================================

    public boolean hasRole(Role role) {

        return getCurrentUser().hasRole(role);
    }

    public boolean hasAnyRole(Role... roles) {

        AuthenticatedUserContext currentUser =
                getCurrentUser();

        if (roles == null || roles.length == 0) {

            return false;
        }

        return Arrays.stream(roles)
                .anyMatch(currentUser::hasRole);
    }

    public void requireRole(Role role) {

        if (!hasRole(role)) {

            throw forbidden();
        }
    }

    public void requireAnyRole(Role... roles) {

        if (!hasAnyRole(roles)) {

            throw forbidden();
        }
    }

    // =========================================
    // Permission checks
    // =========================================

    public boolean hasPermission(
            Permission permission) {

        return getCurrentUser()
                .hasPermission(permission);
    }

    public boolean hasAnyPermission(
            Permission... permissions) {

        AuthenticatedUserContext currentUser =
                getCurrentUser();

        if (permissions == null
                || permissions.length == 0) {

            return false;
        }

        return Arrays.stream(permissions)
                .anyMatch(currentUser::hasPermission);
    }

    public boolean hasAllPermissions(
            Permission... permissions) {

        AuthenticatedUserContext currentUser =
                getCurrentUser();

        if (permissions == null
                || permissions.length == 0) {

            return false;
        }

        return Arrays.stream(permissions)
                .allMatch(currentUser::hasPermission);
    }

    public void requirePermission(
            Permission permission) {

        if (!hasPermission(permission)) {

            throw forbidden();
        }
    }

    public void requireAnyPermission(
            Permission... permissions) {

        if (!hasAnyPermission(permissions)) {

            throw forbidden();
        }
    }

    public void requireAllPermissions(
            Permission... permissions) {

        if (!hasAllPermissions(permissions)) {

            throw forbidden();
        }
    }

    // =========================================
    // Ownership checks
    // =========================================

    public boolean isCurrentUser(Long userId) {

        return getCurrentUser().isOwner(userId);
    }

    public void requireCurrentUser(Long userId) {

        if (!isCurrentUser(userId)) {

            throw forbidden();
        }
    }

    public boolean isAdminOrCurrentUser(Long userId) {

        AuthenticatedUserContext currentUser =
                getCurrentUser();

        if (userId == null || userId <= 0) {

            return false;
        }

        return currentUser.isAdmin()
                || currentUser.isOwner(userId);
    }

    public void requireAdminOrCurrentUser(
            Long userId) {

        if (!isAdminOrCurrentUser(userId)) {

            throw forbidden();
        }
    }

    // =========================================
    // Role-specific requirements
    // =========================================

    public void requireAdmin() {

        requireRole(Role.ADMIN);
    }

    public void requireTrainer() {

        requireRole(Role.TRAINER);
    }

    public void requireLearner() {

        requireRole(Role.LEARNER);
    }

    public void requireAdminOrTrainer() {

        requireAnyRole(
                Role.ADMIN,
                Role.TRAINER
        );
    }

    // =========================================
    // Error handling
    // =========================================

    private ForbiddenException forbidden() {

        return new ForbiddenException(
                "You do not have permission to perform this operation"
        );
    }
}
