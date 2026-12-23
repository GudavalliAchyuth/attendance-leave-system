package com.calibo.attendance.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ChangeUsernameRequest(
        @NotBlank @Size(min = 3, max = 100)
        @Pattern(regexp = "^[A-Za-z0-9_.-]+$") String username,
        @NotBlank @Size(max = 72) String currentPassword
) {
    @Override public String toString() { return "ChangeUsernameRequest[redacted]"; }
}
