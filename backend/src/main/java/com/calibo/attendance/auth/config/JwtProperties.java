package com.calibo.attendance.auth.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.Base64;

@Validated
@ConfigurationProperties(prefix = "app.security.jwt")
public record JwtProperties(

        @NotBlank
        String secret,

        @NotBlank
        String issuer,

        @NotBlank
        String audience,

        @NotNull
        Duration accessTokenExpiration

) {

    @AssertTrue(
            message = "JWT signing key must be valid Base64 and contain at least 32 bytes"
    )
    public boolean isSigningKeyValid() {

        if (secret == null || secret.isBlank()) {
            return false;
        }

        try {

            byte[] decodedKey =
                    Base64.getDecoder().decode(secret);

            return decodedKey.length >= 32;

        } catch (IllegalArgumentException exception) {

            return false;
        }
    }

    @AssertTrue(
            message = "Access token expiration must be between 1 and 60 minutes"
    )
    public boolean isAccessTokenExpirationValid() {

        if (accessTokenExpiration == null) {
            return false;
        }

        return accessTokenExpiration.compareTo(
                Duration.ofMinutes(1)
        ) >= 0

                && accessTokenExpiration.compareTo(
                Duration.ofMinutes(60)
        ) <= 0;
    }

    @Override
    public String toString() {

        return "JwtProperties[" +
                "secret=REDACTED" +
                ", issuer=" + issuer +
                ", audience=" + audience +
                ", accessTokenExpiration=" +
                accessTokenExpiration +
                "]";
    }
}