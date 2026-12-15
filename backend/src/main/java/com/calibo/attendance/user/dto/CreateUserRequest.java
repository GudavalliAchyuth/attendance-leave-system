package com.calibo.attendance.user.dto;

import com.calibo.attendance.common.validation.annotation.ValidPassword;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(

        @NotBlank(message = "Username is required")
        @Size(
                min = 3,
                max = 100,
                message = "Username must contain 3 to 100 characters"
        )
        @Pattern(
                regexp = "^[A-Za-z0-9_.-]+$",
                message = "Username contains invalid characters"
        )
        String username,

        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email address")
        @Size(max = 255)
        String email,

        @NotBlank(message = "Password is required")
        @ValidPassword
        String password,

        @NotBlank(message = "Full name is required")
        @Size(max = 150)
        String fullName,

        @Size(max = 20)
        @Pattern(
                regexp = "^$|^\\+?[0-9][0-9 ()-]{6,19}$",
                message = "Enter a valid phone number"
        )
        String phone

) {

    @Override
    public String toString() {

        return "CreateUserRequest[credentials=REDACTED]";
    }
}