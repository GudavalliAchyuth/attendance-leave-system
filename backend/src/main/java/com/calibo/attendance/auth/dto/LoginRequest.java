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
        String password,
        @Size(max = 128) String newPassword,
        @Size(max = 6) String emailOtp,
        @Size(max = 64) String setupToken

) {
    public LoginRequest(String identifier, String password, String newPassword, String emailOtp) {
        this(identifier, password, newPassword, emailOtp, null);
    }

    public LoginRequest(String identifier, String password) {
        this(identifier, password, null, null);
    }

    @Override
    public String toString() {
        return "LoginRequest[credentials=REDACTED]";
    }
}
