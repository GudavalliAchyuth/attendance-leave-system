package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.config.JwtConfiguration;
import com.calibo.attendance.auth.config.JwtProperties;
import com.calibo.attendance.auth.security.CustomUserDetails;

import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.UnauthorizedException;

import com.calibo.attendance.user.entity.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;

import javax.crypto.SecretKey;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import java.util.Base64;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtServiceTest {

    private static final Instant NOW =
            Instant.parse("2026-12-15T10:00:00Z");

    private static final String ISSUER =
            "calibo-attendance-test";

    private static final String AUDIENCE =
            "calibo-attendance-test-api";

    private static final Duration EXPIRATION =
            Duration.ofMinutes(15);

    private static final Long USER_ID = 100L;

    private JwtService jwtService;

    private JwtEncoder jwtEncoder;

    private JwtConfiguration configuration;

    private Clock clock;

    @BeforeEach
    void setUp() {

        clock = Clock.fixed(
                NOW,
                ZoneOffset.UTC
        );

        configuration =
                new JwtConfiguration();

        JwtProperties properties =
                createProperties((byte) 1);

        SecretKey signingKey =
                configuration.jwtSigningKey(
                        properties
                );

        jwtEncoder =
                configuration.jwtEncoder(
                        signingKey
                );

        jwtService = new JwtService(
                jwtEncoder,
                configuration.jwtDecoder(
                        signingKey,
                        properties,
                        clock
                ),
                properties,
                clock
        );
    }

    private JwtProperties createProperties(
            byte keyValue) {

        byte[] key = new byte[32];

        Arrays.fill(key, keyValue);

        return new JwtProperties(
                Base64.getEncoder()
                        .encodeToString(key),
                ISSUER,
                AUDIENCE,
                EXPIRATION
        );
    }

    private CustomUserDetails createUserDetails(
            Role role,
            boolean active) {

        User user = mock(User.class);
        when(user.getSecurityVersion()).thenReturn(7L);

        when(user.getId())
                .thenReturn(USER_ID);

        when(user.getUsername())
                .thenReturn("attendance_user");

        when(user.getEmail())
                .thenReturn("attendance@example.com");

        when(user.getPasswordHash())
                .thenReturn("test-password-hash");

        when(user.getRole())
                .thenReturn(role);

        when(user.isActive())
                .thenReturn(active);

        return new CustomUserDetails(user);
    }

    private String generateToken(Role role) {

        return jwtService.generateAccessToken(
                createUserDetails(role, true)
        );
    }

    private String createCustomToken(
            String issuer,
            String audience,
            String subject,
            String role,
            String tokenType,
            Instant issuedAt,
            Instant expiresAt) {

        JwtClaimsSet claims =
                JwtClaimsSet.builder()

                        .issuer(issuer)

                        .audience(List.of(audience))

                        .subject(subject)

                        .issuedAt(issuedAt)

                        .notBefore(issuedAt)

                        .expiresAt(expiresAt)

                        .id(UUID.randomUUID().toString())

                        .claim("role", role)

                        .claim("token_type", tokenType)
                        .claim("security_version", 7L)

                        .build();

        JwsHeader header =
                JwsHeader.with(MacAlgorithm.HS256)
                        .type("JWT")
                        .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(
                        header,
                        claims
                )
        ).getTokenValue();
    }

    @Test
    void shouldGenerateAccessToken() {

        String token = generateToken(Role.ADMIN);

        assertNotNull(token);

        assertFalse(token.isBlank());

        assertEquals(
                3,
                token.split("\\.").length
        );
    }

    @Test
    void shouldDecodeValidToken() {

        Jwt jwt = jwtService.decodeAccessToken(
                generateToken(Role.ADMIN)
        );

        assertNotNull(jwt);

        assertEquals(
                USER_ID.toString(),
                jwt.getSubject()
        );
    }

    @Test
    void shouldExtractCorrectUserId() {

        assertEquals(
                USER_ID,
                jwtService.extractUserId(
                        generateToken(Role.ADMIN)
                )
        );
    }

    @Test
    void shouldExtractAdminRole() {

        assertEquals(
                Role.ADMIN,
                jwtService.extractRole(
                        generateToken(Role.ADMIN)
                )
        );
    }

    @Test
    void shouldExtractTrainerRole() {

        assertEquals(
                Role.TRAINER,
                jwtService.extractRole(
                        generateToken(Role.TRAINER)
                )
        );
    }

    @Test
    void shouldExtractLearnerRole() {

        assertEquals(
                Role.LEARNER,
                jwtService.extractRole(
                        generateToken(Role.LEARNER)
                )
        );
    }

    @Test
    void shouldContainCorrectIssuer() {

        Jwt jwt = jwtService.decodeAccessToken(
                generateToken(Role.ADMIN)
        );

        assertEquals(
                ISSUER,
                jwt.getClaimAsString("iss")
        );
    }

    @Test
    void shouldContainCorrectAudience() {

        Jwt jwt = jwtService.decodeAccessToken(
                generateToken(Role.ADMIN)
        );

        assertEquals(
                List.of(AUDIENCE),
                jwt.getAudience()
        );
    }

    @Test
    void shouldContainCorrectIssuedAt() {

        Jwt jwt = jwtService.decodeAccessToken(
                generateToken(Role.ADMIN)
        );

        assertEquals(
                NOW,
                jwt.getIssuedAt()
        );
    }

    @Test
    void shouldContainCorrectExpiration() {

        Jwt jwt = jwtService.decodeAccessToken(
                generateToken(Role.ADMIN)
        );

        assertEquals(
                NOW.plus(EXPIRATION),
                jwt.getExpiresAt()
        );
    }

    @Test
    void shouldContainAccessTokenType() {

        Jwt jwt = jwtService.decodeAccessToken(
                generateToken(Role.ADMIN)
        );

        assertEquals(
                "access",
                jwt.getClaimAsString("token_type")
        );
    }

    @Test
    void shouldUseHs256Algorithm() {

        Jwt jwt = jwtService.decodeAccessToken(
                generateToken(Role.ADMIN)
        );

        assertEquals(
                "HS256",
                jwt.getHeaders().get("alg")
        );
    }

    @Test
    void shouldGenerateUniqueTokenIds() {

        Jwt first = jwtService.decodeAccessToken(
                generateToken(Role.ADMIN)
        );

        Jwt second = jwtService.decodeAccessToken(
                generateToken(Role.ADMIN)
        );

        assertNotNull(first.getId());

        assertNotNull(second.getId());

        assertNotEquals(
                first.getId(),
                second.getId()
        );
    }

    @Test
    void shouldNotExposeSensitiveUserInformation() {

        Jwt jwt = jwtService.decodeAccessToken(
                generateToken(Role.ADMIN)
        );

        String claims = jwt.getClaims().toString();

        assertFalse(
                claims.contains("test-password-hash")
        );

        assertFalse(
                claims.contains("attendance@example.com")
        );

        assertFalse(
                claims.contains("attendance_user")
        );

        assertFalse(
                jwt.getClaims().containsKey("password")
        );
    }

    @Test
    void shouldReturnExpirationInSeconds() {

        assertEquals(
                900L,
                jwtService
                        .getAccessTokenExpirationSeconds()
        );
    }

    @Test
    void shouldRejectNullToken() {

        assertThrows(
                UnauthorizedException.class,
                () -> jwtService.decodeAccessToken(null)
        );
    }

    @Test
    void shouldRejectBlankToken() {

        assertThrows(
                UnauthorizedException.class,
                () -> jwtService.decodeAccessToken("   ")
        );
    }

    @Test
    void shouldRejectMalformedToken() {

        assertThrows(
                UnauthorizedException.class,
                () -> jwtService.decodeAccessToken(
                        "invalid.jwt.token"
                )
        );
    }

    @Test
    void shouldRejectModifiedSignature() {

        String token = generateToken(Role.ADMIN);

        String[] parts = token.split("\\.");

        char replacement =
                parts[2].charAt(0) == 'A'
                        ? 'B'
                        : 'A';

        String modifiedSignature =
                replacement + parts[2].substring(1);

        String modifiedToken =
                parts[0] + "." +
                parts[1] + "." +
                modifiedSignature;

        assertThrows(
                UnauthorizedException.class,
                () -> jwtService.decodeAccessToken(
                        modifiedToken
                )
        );
    }

    @Test
    void shouldRejectIncorrectSigningKey() {

        JwtProperties otherProperties =
                createProperties((byte) 2);

        SecretKey otherKey =
                configuration.jwtSigningKey(
                        otherProperties
                );

        JwtService otherService =
                new JwtService(
                        configuration.jwtEncoder(otherKey),
                        configuration.jwtDecoder(
                                otherKey,
                                otherProperties,
                                clock
                        ),
                        otherProperties,
                        clock
                );

        String token = generateToken(Role.ADMIN);

        assertThrows(
                UnauthorizedException.class,
                () -> otherService.decodeAccessToken(token)
        );
    }

    @Test
    void shouldRejectExpiredToken() {

        String token = createCustomToken(
                ISSUER,
                AUDIENCE,
                "100",
                "ADMIN",
                "access",
                NOW.minusSeconds(1000),
                NOW.minusSeconds(100)
        );

        assertThrows(
                UnauthorizedException.class,
                () -> jwtService.decodeAccessToken(token)
        );
    }

    @Test
    void shouldRejectIncorrectIssuer() {

        String token = createCustomToken(
                "incorrect-issuer",
                AUDIENCE,
                "100",
                "ADMIN",
                "access",
                NOW,
                NOW.plus(EXPIRATION)
        );

        assertThrows(
                UnauthorizedException.class,
                () -> jwtService.decodeAccessToken(token)
        );
    }

    @Test
    void shouldRejectIncorrectAudience() {

        String token = createCustomToken(
                ISSUER,
                "incorrect-audience",
                "100",
                "ADMIN",
                "access",
                NOW,
                NOW.plus(EXPIRATION)
        );

        assertThrows(
                UnauthorizedException.class,
                () -> jwtService.decodeAccessToken(token)
        );
    }

    @Test
    void shouldRejectInvalidRole() {

        String token = createCustomToken(
                ISSUER,
                AUDIENCE,
                "100",
                "SUPER_ADMIN",
                "access",
                NOW,
                NOW.plus(EXPIRATION)
        );

        assertThrows(
                UnauthorizedException.class,
                () -> jwtService.decodeAccessToken(token)
        );
    }

    @Test
    void shouldRejectInvalidSubject() {

        String token = createCustomToken(
                ISSUER,
                AUDIENCE,
                "invalid-user-id",
                "ADMIN",
                "access",
                NOW,
                NOW.plus(EXPIRATION)
        );

        assertThrows(
                UnauthorizedException.class,
                () -> jwtService.decodeAccessToken(token)
        );
    }

    @Test
    void shouldRejectNegativeUserId() {

        String token = createCustomToken(
                ISSUER,
                AUDIENCE,
                "-100",
                "ADMIN",
                "access",
                NOW,
                NOW.plus(EXPIRATION)
        );

        assertThrows(
                UnauthorizedException.class,
                () -> jwtService.decodeAccessToken(token)
        );
    }

    @Test
    void shouldRejectIncorrectTokenType() {

        String token = createCustomToken(
                ISSUER,
                AUDIENCE,
                "100",
                "ADMIN",
                "refresh",
                NOW,
                NOW.plus(EXPIRATION)
        );

        assertThrows(
                UnauthorizedException.class,
                () -> jwtService.decodeAccessToken(token)
        );
    }

    @Test
    void shouldRejectExcessiveTokenLifetime() {

        String token = createCustomToken(
                ISSUER,
                AUDIENCE,
                "100",
                "ADMIN",
                "access",
                NOW,
                NOW.plus(Duration.ofHours(2))
        );

        assertThrows(
                UnauthorizedException.class,
                () -> jwtService.decodeAccessToken(token)
        );
    }

    @Test
    void shouldRejectFutureIssuedToken() {

        String token = createCustomToken(
                ISSUER,
                AUDIENCE,
                "100",
                "ADMIN",
                "access",
                NOW.plusSeconds(120),
                NOW.plusSeconds(120).plus(EXPIRATION)
        );

        assertThrows(
                UnauthorizedException.class,
                () -> jwtService.decodeAccessToken(token)
        );
    }

    @Test
    void shouldRejectInactiveUserTokenGeneration() {

        CustomUserDetails details =
                createUserDetails(
                        Role.LEARNER,
                        false
                );

        assertThrows(
                UnauthorizedException.class,
                () -> jwtService.generateAccessToken(
                        details
                )
        );
    }

    @Test
    void shouldIncludeCurrentSecurityVersion() {
        Jwt jwt = jwtService.decodeAccessToken(generateToken(Role.ADMIN));
        assertEquals(7L, ((Number) jwt.getClaims().get("security_version")).longValue());
    }

}
