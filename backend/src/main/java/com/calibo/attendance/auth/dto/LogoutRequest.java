package com.calibo.attendance.auth.dto;

import jakarta.validation.constraints.Size;

public record LogoutRequest(

        @Size(
                max = 512,
                message = "Invalid refresh token"
        )
        String refreshToken

) {
    @Override
    public String toString() {
        return "LogoutRequest[token=REDACTED]";
    }
}