package com.calibo.attendance.auth.dto;

import com.calibo.attendance.common.validation.annotation.ValidPassword;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(

        @NotBlank(message = "Current password is required")
        @Size(max = 128)
        String currentPassword,

        @NotBlank(message = "New password is required")
        @ValidPassword
        String newPassword,

        @NotBlank(message = "Password confirmation is required")
        @Size(max = 128)
        String confirmPassword

) {

    @AssertTrue(message = "Passwords do not match")
    public boolean isPasswordConfirmed() {

        return newPassword == null
                || confirmPassword == null
                || newPassword.equals(confirmPassword);
    }

    @AssertTrue(
            message = "New password must differ from current password"
    )
    public boolean isNewPasswordDifferent() {

        return currentPassword == null
                || newPassword == null
                || !currentPassword.equals(newPassword);
    }

    @Override
    public String toString() {

        return "ChangePasswordRequest[credentials=REDACTED]";
    }
}