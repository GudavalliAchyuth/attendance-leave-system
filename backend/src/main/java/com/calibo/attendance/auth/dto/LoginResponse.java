package com.calibo.attendance.auth.dto;

public record LoginResponse(

        String accessToken,

        String tokenType,

        long expiresIn,

        AuthenticatedUserResponse user

) {
    @Override
    public String toString() {
        return "LoginResponse[token=REDACTED]";
    }
}