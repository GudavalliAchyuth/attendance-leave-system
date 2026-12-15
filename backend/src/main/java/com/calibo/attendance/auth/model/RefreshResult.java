package com.calibo.attendance.auth.model;

import com.calibo.attendance.auth.dto.TokenResponse;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.util.Objects;

public record RefreshResult(

        TokenResponse response,

        @JsonIgnore
        IssuedRefreshToken refreshToken

) {

    public RefreshResult {

        Objects.requireNonNull(
                response,
                "Token response is required"
        );

        Objects.requireNonNull(
                refreshToken,
                "Refresh token is required"
        );
    }

    @Override
    public String toString() {

        return "RefreshResult[" +
                "response=REDACTED" +
                ", refreshToken=REDACTED" +
                "]";
    }
}