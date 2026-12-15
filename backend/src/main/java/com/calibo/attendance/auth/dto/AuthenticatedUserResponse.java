package com.calibo.attendance.auth.dto;

import com.calibo.attendance.common.enums.Role;

import java.time.Instant;

public record AuthenticatedUserResponse(

        Long id,

        String username,

        String email,

        String fullName,

        String phone,

        Role role,

        boolean active,

        Long learnerId,

        Long trainerId,

        Instant lastLoginAt

) {
}