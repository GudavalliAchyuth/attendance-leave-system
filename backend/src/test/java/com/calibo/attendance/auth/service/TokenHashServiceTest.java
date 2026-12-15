package com.calibo.attendance.auth.service;

import com.calibo.attendance.common.exception.UnauthorizedException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

class TokenHashServiceTest {

    private SecureTokenService secureTokenService;

    private TokenHashService tokenHashService;

    @BeforeEach
    void setUp() {

        secureTokenService =
                new SecureTokenService(
                        new SecureRandom()
                );

        tokenHashService =
                new TokenHashService(
                        secureTokenService
                );
    }

    @Test
    @DisplayName("Should hash a valid token")
    void shouldHashValidToken() {

        String token =
                secureTokenService.generateToken();

        String hash =
                tokenHashService.hashToken(token);

        assertNotNull(hash);

        assertFalse(hash.isBlank());
    }

    @Test
    @DisplayName("Should generate a 64-character hash")
    void shouldGenerateCorrectHashLength() {

        String token =
                secureTokenService.generateToken();

        assertEquals(
                64,
                tokenHashService.hashToken(token).length()
        );
    }

    @Test
    @DisplayName("Should generate lowercase hexadecimal hash")
    void shouldGenerateHexadecimalHash() {

        String token =
                secureTokenService.generateToken();

        String hash =
                tokenHashService.hashToken(token);

        assertTrue(
                hash.matches("^[a-f0-9]{64}$")
        );
    }

    @Test
    @DisplayName("Should not return the original token")
    void shouldNotReturnOriginalToken() {

        String token =
                secureTokenService.generateToken();

        assertNotEquals(
                token,
                tokenHashService.hashToken(token)
        );
    }

    @Test
    @DisplayName("Should generate identical hashes for identical tokens")
    void shouldGenerateDeterministicHash() {

        String token =
                secureTokenService.generateToken();

        String firstHash =
                tokenHashService.hashToken(token);

        String secondHash =
                tokenHashService.hashToken(token);

        assertEquals(
                firstHash,
                secondHash
        );
    }

    @Test
    @DisplayName("Should generate different hashes for different tokens")
    void shouldGenerateDifferentHashes() {

        String firstToken = "A".repeat(43);

        String secondToken = "B" + "A".repeat(42);

        assertNotEquals(
                tokenHashService.hashToken(firstToken),
                tokenHashService.hashToken(secondToken)
        );
    }

    @Test
    @DisplayName("Should produce the correct SHA-256 digest")
    void shouldProduceCorrectSha256Digest()
            throws Exception {

        String token = "A".repeat(43);

        MessageDigest digest =
                MessageDigest.getInstance("SHA-256");

        String expectedHash =
                HexFormat.of().formatHex(
                        digest.digest(
                                token.getBytes(
                                        StandardCharsets.UTF_8
                                )
                        )
                );

        assertEquals(
                expectedHash,
                tokenHashService.hashToken(token)
        );
    }

    @Test
    @DisplayName("Should reject null token")
    void shouldRejectNullToken() {

        assertThrows(
                UnauthorizedException.class,
                () -> tokenHashService.hashToken(null)
        );
    }

    @Test
    @DisplayName("Should reject empty token")
    void shouldRejectEmptyToken() {

        assertThrows(
                UnauthorizedException.class,
                () -> tokenHashService.hashToken("")
        );
    }

    @Test
    @DisplayName("Should reject blank token")
    void shouldRejectBlankToken() {

        assertThrows(
                UnauthorizedException.class,
                () -> tokenHashService.hashToken("   ")
        );
    }

    @Test
    @DisplayName("Should reject short token")
    void shouldRejectShortToken() {

        assertThrows(
                UnauthorizedException.class,
                () -> tokenHashService.hashToken(
                        "A".repeat(42)
                )
        );
    }

    @Test
    @DisplayName("Should reject oversized token")
    void shouldRejectOversizedToken() {

        assertThrows(
                UnauthorizedException.class,
                () -> tokenHashService.hashToken(
                        "A".repeat(44)
                )
        );
    }

    @Test
    @DisplayName("Should reject invalid token characters")
    void shouldRejectInvalidCharacters() {

        assertThrows(
                UnauthorizedException.class,
                () -> tokenHashService.hashToken(
                        "A".repeat(42) + "@"
                )
        );
    }

    @Test
    @DisplayName("Should reject padded tokens")
    void shouldRejectPaddedToken() {

        String token =
                secureTokenService.generateToken();

        assertThrows(
                UnauthorizedException.class,
                () -> tokenHashService.hashToken(
                        token + "="
                )
        );
    }

    @Test
    @DisplayName("Should reject tokens containing whitespace")
    void shouldRejectWhitespace() {

        assertThrows(
                UnauthorizedException.class,
                () -> tokenHashService.hashToken(
                        "A".repeat(42) + " "
                )
        );
    }

    @Test
    @DisplayName("Should reject non-canonical token encoding")
    void shouldRejectNonCanonicalEncoding() {

        assertThrows(
                UnauthorizedException.class,
                () -> tokenHashService.hashToken(
                        "A".repeat(42) + "B"
                )
        );
    }

    @Test
    @DisplayName("Should return a safe error message")
    void shouldReturnSafeErrorMessage() {

        String invalidToken =
                "sensitive-invalid-token";

        UnauthorizedException exception =
                assertThrows(
                        UnauthorizedException.class,
                        () -> tokenHashService.hashToken(
                                invalidToken
                        )
                );

        assertEquals(
                "Invalid or expired token",
                exception.getMessage()
        );

        assertFalse(
                exception.getMessage()
                        .contains(invalidToken)
        );
    }

    @Test
    @DisplayName("Should reject missing secure token service")
    void shouldRejectNullSecureTokenService() {

        assertThrows(
                NullPointerException.class,
                () -> new TokenHashService(null)
        );
    }
}