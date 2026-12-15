package com.calibo.attendance.auth.model;

import com.calibo.attendance.auth.dto.LoginResponse;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.Objects;

public record LoginResult(

        LoginResponse response,

        @JsonIgnore
        IssuedRefreshToken refreshToken

) {

    public LoginResult {

        Objects.requireNonNull(
                response,
                "Login response is required"
        );

        Objects.requireNonNull(
                refreshToken,
                "Refresh token is required"
        );
    }

    @Override
    public String toString() {

        return "LoginResult[" +
                "response=REDACTED" +
                ", refreshToken=REDACTED" +
                "]";
    }
}