package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.config.JwtProperties;
import com.calibo.attendance.auth.security.CustomUserDetails;

import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.UnauthorizedException;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;

import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;

import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class JwtService {

    private static final String ACCESS_TOKEN_TYPE =
            "access";

    private final JwtEncoder jwtEncoder;

    private final JwtDecoder jwtDecoder;

    private final JwtProperties jwtProperties;

    private final Clock clock;

    public JwtService(
            JwtEncoder jwtEncoder,
            JwtDecoder jwtDecoder,
            JwtProperties jwtProperties,
            Clock clock) {

        this.jwtEncoder = Objects.requireNonNull(
                jwtEncoder
        );

        this.jwtDecoder = Objects.requireNonNull(
                jwtDecoder
        );

        this.jwtProperties = Objects.requireNonNull(
                jwtProperties
        );

        this.clock = Objects.requireNonNull(
                clock
        );
    }

    /**
     * Generates a signed access token for an active user.
     */
    public String generateAccessToken(
            CustomUserDetails userDetails) {

        Objects.requireNonNull(
                userDetails,
                "User details are required"
        );

        if (!userDetails.isEnabled()) {

            throw new UnauthorizedException(
                    "Authentication failed"
            );
        }

        Instant issuedAt = clock.instant()
                .truncatedTo(ChronoUnit.SECONDS);

        Instant expiresAt = issuedAt.plus(
                jwtProperties.accessTokenExpiration()
        );

        JwtClaimsSet claims = JwtClaimsSet.builder()

                .issuer(
                        jwtProperties.issuer()
                )

                .subject(
                        userDetails.getUserId().toString()
                )

                .audience(
                        List.of(jwtProperties.audience())
                )

                .issuedAt(issuedAt)

                .notBefore(issuedAt)

                .expiresAt(expiresAt)

                .id(UUID.randomUUID().toString())

                .claim(
                        "role",
                        userDetails.getRole().name()
                )

                .claim(
                        "token_type",
                        ACCESS_TOKEN_TYPE
                )

                .claim("security_version", userDetails.getSecurityVersion())
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .type("JWT")
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(
                        header,
                        claims
                )
        ).getTokenValue();
    }

    /**
     * Validates and decodes a signed access token.
     */
    public Jwt decodeAccessToken(
            String accessToken) {

        if (accessToken == null
                || accessToken.isBlank()) {

            throw new UnauthorizedException(
                    "Invalid or expired access token"
            );
        }

        try {

            return jwtDecoder.decode(
                    accessToken
            );

        } catch (JwtException
                 | IllegalArgumentException exception) {

            throw new UnauthorizedException(
                    "Invalid or expired access token"
            );
        }
    }

    /**
     * Extracts the user ID after token validation.
     */
    public Long extractUserId(
            String accessToken) {

        Jwt jwt = decodeAccessToken(
                accessToken
        );

        return Long.valueOf(
                jwt.getSubject()
        );
    }

    /**
     * Extracts the issued role after token validation.
     */
    public Role extractRole(
            String accessToken) {

        Jwt jwt = decodeAccessToken(
                accessToken
        );

        return Role.valueOf(
                jwt.getClaimAsString("role")
        );
    }

    /**
     * Returns the configured access token lifetime
     * in seconds.
     */
    public long getAccessTokenExpirationSeconds() {

        return jwtProperties
                .accessTokenExpiration()
                .toSeconds();
    }
}
