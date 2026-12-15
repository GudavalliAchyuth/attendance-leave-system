package com.calibo.attendance.auth.config;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.net.URI;
import java.time.Duration;
import java.util.List;

@Validated
@ConfigurationProperties(prefix = "app.security.auth")
public record AuthProperties(

        @Min(10)
        @Max(14)
        int bcryptStrength,

        @NotNull
        Duration refreshTokenExpiration,

        @NotBlank
        @Pattern(
                regexp = "^[A-Za-z0-9_-]+$",
                message = "Invalid refresh cookie name"
        )
        String refreshCookieName,

        boolean cookieSecure,

        @NotBlank
        @Pattern(
                regexp = "Strict|Lax|None",
                message = "Invalid SameSite policy"
        )
        String cookieSameSite,

        @NotEmpty
        List<@NotBlank String> allowedOrigins

) {

    public AuthProperties {

        allowedOrigins = allowedOrigins == null
                ? List.of()
                : List.copyOf(allowedOrigins);
    }

    @AssertTrue(
            message = "Refresh token expiration must be between 1 hour and 30 days"
    )
    public boolean isRefreshTokenExpirationValid() {

        if (refreshTokenExpiration == null) {
            return false;
        }

        return refreshTokenExpiration.compareTo(
                Duration.ofHours(1)
        ) >= 0

                && refreshTokenExpiration.compareTo(
                Duration.ofDays(30)
        ) <= 0;
    }

    @AssertTrue(
            message = "SameSite=None requires a Secure cookie"
    )
    public boolean isCookiePolicyValid() {

        return !"None".equals(cookieSameSite)
                || cookieSecure;
    }

    @AssertTrue(
            message = "Allowed origins must contain valid explicit HTTP or HTTPS origins"
    )
    public boolean isAllowedOriginsValid() {

        if (allowedOrigins.isEmpty()) {
            return false;
        }

        for (String origin : allowedOrigins) {

            try {

                URI uri = URI.create(origin);

                boolean validScheme =
                        "http".equalsIgnoreCase(uri.getScheme())
                        || "https".equalsIgnoreCase(uri.getScheme());

                if (!validScheme
                        || uri.getHost() == null
                        || uri.getUserInfo() != null
                        || uri.getQuery() != null
                        || uri.getFragment() != null
                        || (uri.getPath() != null
                        && !uri.getPath().isEmpty())
                        || uri.getPort() > 65535
                        || uri.getPort() == 0) {

                    return false;
                }

            } catch (IllegalArgumentException exception) {

                return false;
            }
        }

        return true;
    }
}