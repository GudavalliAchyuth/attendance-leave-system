package com.calibo.attendance.auth.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SecureTokenServiceTest {

    private SecureTokenService secureTokenService;

    @BeforeEach
    void setUp() {

        secureTokenService =
                new SecureTokenService(
                        new SecureRandom()
                );
    }

    @Test
    @DisplayName("Should generate a non-null token")
    void shouldGenerateNonNullToken() {

        assertNotNull(
                secureTokenService.generateToken()
        );
    }

    @Test
    @DisplayName("Should generate a non-empty token")
    void shouldGenerateNonEmptyToken() {

        assertFalse(
                secureTokenService
                        .generateToken()
                        .isBlank()
        );
    }

    @Test
    @DisplayName("Should generate a 43-character token")
    void shouldGenerateCorrectTokenLength() {

        assertEquals(
                43,
                secureTokenService
                        .generateToken()
                        .length()
        );
    }

    @Test
    @DisplayName("Should generate a URL-safe token")
    void shouldGenerateUrlSafeToken() {

        String token =
                secureTokenService.generateToken();

        assertTrue(
                token.matches("^[A-Za-z0-9_-]{43}$")
        );
    }

    @Test
    @DisplayName("Should generate 32 bytes of token data")
    void shouldGenerateCorrectTokenBytes() {

        String token =
                secureTokenService.generateToken();

        byte[] decoded =
                Base64.getUrlDecoder()
                        .decode(token);

        assertEquals(32, decoded.length);
    }

    @Test
    @DisplayName("Should generate tokens without padding")
    void shouldGenerateTokenWithoutPadding() {

        String token =
                secureTokenService.generateToken();

        assertFalse(token.contains("="));
    }

    @Test
    @DisplayName("Should generate different consecutive tokens")
    void shouldGenerateDifferentTokens() {

        String first =
                secureTokenService.generateToken();

        String second =
                secureTokenService.generateToken();

        assertNotEquals(first, second);
    }

    @Test
    @DisplayName("Should generate 1000 distinct tokens")
    void shouldGenerateUniqueTokens() {

        Set<String> tokens = new HashSet<>();

        for (int i = 0; i < 1000; i++) {

            assertTrue(
                    tokens.add(
                            secureTokenService.generateToken()
                    )
            );
        }

        assertEquals(1000, tokens.size());
    }

    @Test
    @DisplayName("Should validate a generated token")
    void shouldValidateGeneratedToken() {

        String token =
                secureTokenService.generateToken();

        assertTrue(
                secureTokenService
                        .isValidTokenFormat(token)
        );
    }

    @Test
    @DisplayName("Should reject null token")
    void shouldRejectNullToken() {

        assertFalse(
                secureTokenService
                        .isValidTokenFormat(null)
        );
    }

    @Test
    @DisplayName("Should reject empty token")
    void shouldRejectEmptyToken() {

        assertFalse(
                secureTokenService
                        .isValidTokenFormat("")
        );
    }

    @Test
    @DisplayName("Should reject blank token")
    void shouldRejectBlankToken() {

        assertFalse(
                secureTokenService
                        .isValidTokenFormat("   ")
        );
    }

    @Test
    @DisplayName("Should reject short token")
    void shouldRejectShortToken() {

        assertFalse(
                secureTokenService
                        .isValidTokenFormat(
                                "A".repeat(42)
                        )
        );
    }

    @Test
    @DisplayName("Should reject oversized token")
    void shouldRejectOversizedToken() {

        assertFalse(
                secureTokenService
                        .isValidTokenFormat(
                                "A".repeat(44)
                        )
        );
    }

    @Test
    @DisplayName("Should reject token containing invalid characters")
    void shouldRejectInvalidCharacters() {

        assertFalse(
                secureTokenService
                        .isValidTokenFormat(
                                "A".repeat(42) + "@"
                        )
        );
    }

    @Test
    @DisplayName("Should reject standard Base64 characters")
    void shouldRejectStandardBase64Characters() {

        assertFalse(
                secureTokenService
                        .isValidTokenFormat(
                                "A".repeat(42) + "+"
                        )
        );

        assertFalse(
                secureTokenService
                        .isValidTokenFormat(
                                "A".repeat(42) + "/"
                        )
        );
    }

    @Test
    @DisplayName("Should reject padded tokens")
    void shouldRejectPaddedToken() {

        String token =
                secureTokenService.generateToken();

        assertFalse(
                secureTokenService
                        .isValidTokenFormat(token + "=")
        );
    }

    @Test
    @DisplayName("Should reject tokens containing whitespace")
    void shouldRejectWhitespace() {

        assertFalse(
                secureTokenService
                        .isValidTokenFormat(
                                "A".repeat(42) + " "
                        )
        );
    }

    @Test
    @DisplayName("Should reject non-canonical Base64 encoding")
    void shouldRejectNonCanonicalEncoding() {

        String token =
                "A".repeat(42) + "B";

        assertFalse(
                secureTokenService
                        .isValidTokenFormat(token)
        );
    }

    @Test
    @DisplayName("Should accept canonical Base64 encoding")
    void shouldAcceptCanonicalEncoding() {

        String token =
                "A".repeat(43);

        assertTrue(
                secureTokenService
                        .isValidTokenFormat(token)
        );
    }

    @Test
    @DisplayName("Should reject missing secure random generator")
    void shouldRejectNullSecureRandom() {

        assertThrows(
                NullPointerException.class,
                () -> new SecureTokenService(null)
        );
    }
}