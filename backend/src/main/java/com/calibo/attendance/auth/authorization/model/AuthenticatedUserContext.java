
package com.calibo.attendance.auth.authorization.model;

import com.calibo.attendance.common.enums.Role;

import java.util.Objects;
import java.util.Set;

/**
 * Immutable representation of the currently
 * authenticated application user.
 */
public record AuthenticatedUserContext(

        Long userId,

        Role role,

        Set<Permission> permissions

) {

    public AuthenticatedUserContext {

        if (userId == null || userId <= 0) {

            throw new IllegalArgumentException(
                    "User ID must be positive"
            );
        }

        Objects.requireNonNull(
                role,
                "Role must not be null"
        );

        Objects.requireNonNull(
                permissions,
                "Permissions must not be null"
        );

        permissions = Set.copyOf(permissions);
    }

    public boolean isAdmin() {

        return role == Role.ADMIN;
    }

    public boolean isTrainer() {

        return role == Role.TRAINER;
    }

    public boolean isLearner() {

        return role == Role.LEARNER;
    }

    public boolean hasRole(Role requiredRole) {

        return requiredRole != null
                && role == requiredRole;
    }

    public boolean hasPermission(
            Permission permission) {

        return permission != null
                && permissions.contains(permission);
    }

    public boolean isOwner(Long resourceUserId) {

        return resourceUserId != null
                && userId.equals(resourceUserId);
    }
}
