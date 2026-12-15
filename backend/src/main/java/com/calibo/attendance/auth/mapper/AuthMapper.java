package com.calibo.attendance.auth.mapper;

import com.calibo.attendance.auth.dto.AuthenticatedUserResponse;
import com.calibo.attendance.auth.dto.LoginResponse;
import com.calibo.attendance.auth.dto.TokenResponse;
import com.calibo.attendance.user.entity.User;

import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class AuthMapper {

    private static final String TOKEN_TYPE = "Bearer";

    public AuthenticatedUserResponse toAuthenticatedUser(
            User user,
            Long learnerId,
            Long trainerId
    ) {

        Objects.requireNonNull(user, "User is required");

        return new AuthenticatedUserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getRole(),
                user.isActive(),
                learnerId,
                trainerId,
                user.getLastLoginAt()
        );
    }

    public LoginResponse toLoginResponse(
            String accessToken,
            long expiresIn,
            AuthenticatedUserResponse user
    ) {

        Objects.requireNonNull(
                accessToken,
                "Access token is required"
        );

        Objects.requireNonNull(
                user,
                "Authenticated user is required"
        );

        return new LoginResponse(
                accessToken,
                TOKEN_TYPE,
                expiresIn,
                user
        );
    }

    public TokenResponse toTokenResponse(
            String accessToken,
            long expiresIn
    ) {

        Objects.requireNonNull(
                accessToken,
                "Access token is required"
        );

        return new TokenResponse(
                accessToken,
                TOKEN_TYPE,
                expiresIn
        );
    }
}