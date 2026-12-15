package com.calibo.attendance.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(

        @NotBlank(
                message = "Username or email is required"
        )
        @Size(
                max = 255,
                message = "Username or email is too long"
        )
        String identifier,

        @NotBlank(
                message = "Password is required"
        )
        @Size(
                max = 128,
                message = "Password is too long"
        )
        String password

) {
    @Override
    public String toString() {
        return "LoginRequest[credentials=REDACTED]";
    }
}