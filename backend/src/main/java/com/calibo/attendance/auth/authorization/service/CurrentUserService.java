
package com.calibo.attendance.auth.authorization.service;

import com.calibo.attendance.auth.authorization.config.RolePermissionConfiguration;
import com.calibo.attendance.auth.authorization.model.AuthenticatedUserContext;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.UnauthorizedException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class CurrentUserService {

    private final RolePermissionConfiguration
            rolePermissionConfiguration;

    public CurrentUserService(
            RolePermissionConfiguration
                    rolePermissionConfiguration) {

        this.rolePermissionConfiguration =
                Objects.requireNonNull(
                        rolePermissionConfiguration
                );
    }

    public AuthenticatedUserContext getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw unauthorized();
        }

        if (!(authentication
                instanceof JwtAuthenticationToken jwtAuthentication)) {

            throw unauthorized();
        }

        Long userId;
        Role role;

        try {

            userId = Long.valueOf(
                    jwtAuthentication
                            .getToken()
                            .getSubject()
            );

            if (userId <= 0) {

                throw unauthorized();
            }

            role = Role.valueOf(
                    jwtAuthentication
                            .getToken()
                            .getClaimAsString("role")
            );

        } catch (IllegalArgumentException
                 | NullPointerException exception) {

            throw unauthorized();
        }

        String expectedAuthority =
                "ROLE_" + role.name();

        boolean matchingAuthority =
                authentication.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                expectedAuthority.equals(
                                        authority.getAuthority()
                                )
                        );

        if (!matchingAuthority) {

            throw unauthorized();
        }

        return new AuthenticatedUserContext(

                userId,

                role,

                rolePermissionConfiguration
                        .getPermissions(role)
        );
    }

    public Long getCurrentUserId() {

        return getCurrentUser().userId();
    }

    public Role getCurrentRole() {

        return getCurrentUser().role();
    }

    public boolean isAuthenticated() {

        try {

            getCurrentUser();

            return true;

        } catch (UnauthorizedException exception) {

            return false;
        }
    }

    public boolean isAdmin() {

        return getCurrentUser().isAdmin();
    }

    public boolean isTrainer() {

        return getCurrentUser().isTrainer();
    }

    public boolean isLearner() {

        return getCurrentUser().isLearner();
    }

    private UnauthorizedException unauthorized() {

        return new UnauthorizedException(
                "Authentication is required"
        );
    }
}
