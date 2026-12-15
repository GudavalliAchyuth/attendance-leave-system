package com.calibo.attendance.user.dto;

import com.calibo.attendance.common.enums.Role;

import java.time.Instant;

public record UserResponse(

        Long id,

        String username,

        String email,

        String fullName,

        String phone,

        Role role,

        boolean active,

        Instant lastLoginAt,

        Instant createdAt,

        Instant updatedAt

) {
}