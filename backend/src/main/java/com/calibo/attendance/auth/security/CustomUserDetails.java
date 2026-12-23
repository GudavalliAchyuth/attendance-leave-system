package com.calibo.attendance.auth.security;

import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.user.entity.User;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serial;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

public final class CustomUserDetails
        implements UserDetails, CredentialsContainer {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long userId;

    private final long securityVersion;

    private final String username;

    private final String email;

    private String password;

    private final Role role;

    private final boolean active;

    private final List<GrantedAuthority> authorities;

    public CustomUserDetails(User user) {

        Objects.requireNonNull(
                user,
                "User is required"
        );

        this.userId = Objects.requireNonNull(
                user.getId(),
                "User ID is required"
        );

        this.securityVersion =
                user.getSecurityVersion();

        this.username = Objects.requireNonNull(
                user.getUsername(),
                "Username is required"
        );

        this.email = Objects.requireNonNull(
                user.getEmail(),
                "Email is required"
        );

        this.password = Objects.requireNonNull(
                user.getPasswordHash(),
                "Password hash is required"
        );

        this.role = Objects.requireNonNull(
                user.getRole(),
                "User role is required"
        );

        this.active = user.isActive();

        this.authorities = List.of(
                new SimpleGrantedAuthority(
                        "ROLE_" + role.name()
                )
        );
    }

    public Long getUserId() {

        return userId;
    }

    public long getSecurityVersion() {

        return securityVersion;
    }

    public String getEmail() {

        return email;
    }

    public Role getRole() {

        return role;
    }

    @Override
    public Collection<? extends GrantedAuthority>
            getAuthorities() {

        return authorities;
    }

    @Override
    public String getPassword() {

        return password;
    }

    @Override
    public String getUsername() {

        return username;
    }

    @Override
    public boolean isAccountNonExpired() {

        return true;
    }

    @Override
    public boolean isAccountNonLocked() {

        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {

        return true;
    }

    @Override
    public boolean isEnabled() {

        return active;
    }

    @Override
    public void eraseCredentials() {

        this.password = null;
    }

    @Override
    public String toString() {

        return "CustomUserDetails[" +
                "userId=" + userId +
                ", role=" + role +
                ", active=" + active +
                ", credentials=REDACTED" +
                "]";
    }
}