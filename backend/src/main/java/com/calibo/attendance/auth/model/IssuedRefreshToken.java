package com.calibo.attendance.auth.model;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.Instant;
import java.util.Objects;

public record IssuedRefreshToken(

        @JsonIgnore
        String rawToken,

        Instant expiresAt

) {

    public IssuedRefreshToken {

        Objects.requireNonNull(
                rawToken,
                "Refresh token is required"
        );

        Objects.requireNonNull(
                expiresAt,
                "Expiration timestamp is required"
        );

        if (rawToken.isBlank()) {

            throw new IllegalArgumentException(
                    "Refresh token cannot be blank"
            );
        }
    }

    @Override
    public String toString() {

        return "IssuedRefreshToken[" +
                "rawToken=REDACTED" +
                ", expiresAt=" + expiresAt +
                "]";
    }
}