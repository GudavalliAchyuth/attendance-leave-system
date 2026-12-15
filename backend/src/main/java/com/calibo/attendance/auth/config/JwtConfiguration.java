package com.calibo.attendance.auth.config;

import com.calibo.attendance.common.enums.Role;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

@Configuration(proxyBeanMethods = false)
public class JwtConfiguration {

    private static final String KEY_ALGORITHM =
            "HmacSHA256";

    private static final Duration CLOCK_SKEW =
            Duration.ofSeconds(30);

    @Bean
    public SecretKey jwtSigningKey(
            JwtProperties jwtProperties) {

        byte[] keyBytes = Base64.getDecoder()
                .decode(jwtProperties.secret());

        try {

            return new SecretKeySpec(
                    keyBytes,
                    KEY_ALGORITHM
            );

        } finally {

            java.util.Arrays.fill(
                    keyBytes,
                    (byte) 0
            );
        }
    }

    @Bean
    public JwtEncoder jwtEncoder(
            SecretKey jwtSigningKey) {

        return new NimbusJwtEncoder(
                new ImmutableSecret<>(jwtSigningKey)
        );
    }

    @Bean
    public JwtDecoder jwtDecoder(
            SecretKey jwtSigningKey,
            JwtProperties jwtProperties,
            Clock applicationClock) {

        NimbusJwtDecoder decoder =
                NimbusJwtDecoder
                        .withSecretKey(jwtSigningKey)
                        .macAlgorithm(MacAlgorithm.HS256)
                        .build();

        JwtTimestampValidator timestampValidator =
                new JwtTimestampValidator(CLOCK_SKEW);

        timestampValidator.setClock(
                applicationClock
        );

        JwtIssuerValidator issuerValidator =
                new JwtIssuerValidator(
                        jwtProperties.issuer()
                );

        OAuth2TokenValidator<Jwt> audienceValidator =
                jwt -> {

                    if (jwt.getAudience() != null
                            && jwt.getAudience().contains(
                                    jwtProperties.audience()
                            )) {

                        return OAuth2TokenValidatorResult
                                .success();
                    }

                    return invalidToken(
                            "Invalid token audience"
                    );
                };

        OAuth2TokenValidator<Jwt> accessTokenValidator =
                jwt -> validateAccessToken(
                        jwt,
                        jwtProperties,
                        applicationClock
                );

        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        timestampValidator,
                        issuerValidator,
                        audienceValidator,
                        accessTokenValidator
                )
        );

        return decoder;
    }

    private OAuth2TokenValidatorResult validateAccessToken(
            Jwt jwt,
            JwtProperties jwtProperties,
            Clock clock) {

        try {

            String subject = jwt.getSubject();

            String tokenType =
                    jwt.getClaimAsString("token_type");

            String role =
                    jwt.getClaimAsString("role");

            Instant issuedAt = jwt.getIssuedAt();

            Instant expiresAt = jwt.getExpiresAt();

            String tokenId = jwt.getId();

            if (subject == null
                    || subject.isBlank()
                    || tokenId == null
                    || tokenId.isBlank()
                    || issuedAt == null
                    || expiresAt == null
                    || !"access".equals(tokenType)
                    || role == null) {

                return invalidToken(
                        "Required token claims are missing"
                );
            }

            long userId = Long.parseLong(subject);

            if (userId <= 0) {

                return invalidToken(
                        "Invalid token subject"
                );
            }

            Role.valueOf(role);

            if (!expiresAt.isAfter(issuedAt)) {

                return invalidToken(
                        "Invalid token expiration"
                );
            }

            if (issuedAt.isAfter(
                    clock.instant().plus(CLOCK_SKEW)
            )) {

                return invalidToken(
                        "Invalid token issuance time"
                );
            }

            Duration tokenLifetime =
                    Duration.between(
                            issuedAt,
                            expiresAt
                    );

            if (tokenLifetime.compareTo(
                    jwtProperties.accessTokenExpiration()
            ) > 0) {

                return invalidToken(
                        "Invalid token lifetime"
                );
            }

            return OAuth2TokenValidatorResult
                    .success();

        } catch (RuntimeException exception) {

            return invalidToken(
                    "Invalid access token claims"
            );
        }
    }

    private OAuth2TokenValidatorResult invalidToken(
            String description) {

        return OAuth2TokenValidatorResult.failure(
                new OAuth2Error(
                        "invalid_token",
                        description,
                        null
                )
        );
    }
}