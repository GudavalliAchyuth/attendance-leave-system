package com.calibo.attendance.user.mapper;

import com.calibo.attendance.user.dto.UserResponse;
import com.calibo.attendance.user.entity.User;

import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class UserMapper {

    public UserResponse toResponse(User user) {

        Objects.requireNonNull(user, "User is required");

        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getRole(),
                user.isActive(),
                user.getLastLoginAt(),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}