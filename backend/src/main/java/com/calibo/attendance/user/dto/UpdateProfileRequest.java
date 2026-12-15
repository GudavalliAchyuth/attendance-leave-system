package com.calibo.attendance.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(

        @NotBlank(message = "Full name is required")
        @Size(
                max = 150,
                message = "Full name cannot exceed 150 characters"
        )
        String fullName,

        @Size(
                max = 20,
                message = "Phone number cannot exceed 20 characters"
        )
        @Pattern(
                regexp = "^$|^\\+?[0-9][0-9 ()-]{6,19}$",
                message = "Enter a valid phone number"
        )
        String phone

) {
}