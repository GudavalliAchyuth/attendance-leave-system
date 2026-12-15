package com.calibo.attendance.auth.service;

import com.calibo.attendance.common.exception.BadRequestException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class PasswordServiceTest {

    private PasswordService passwordService;

    private static final String VALID_PASSWORD =
            "Attendance@2026";

    @BeforeEach
    void setUp() {

        passwordService = new PasswordService(
                new BCryptPasswordEncoder(4)
        );
    }

    @Test
    @DisplayName("Should encode a valid password")
    void shouldEncodeValidPassword() {

        String encoded =
                passwordService.encode(VALID_PASSWORD);

        assertNotNull(encoded);

        assertNotEquals(
                VALID_PASSWORD,
                encoded
        );

        assertTrue(encoded.startsWith("$2"));
    }

    @Test
    @DisplayName("Should match the correct password")
    void shouldMatchCorrectPassword() {

        String encoded =
                passwordService.encode(VALID_PASSWORD);

        assertTrue(
                passwordService.matches(
                        VALID_PASSWORD,
                        encoded
                )
        );
    }

    @Test
    @DisplayName("Should reject an incorrect password")
    void shouldRejectIncorrectPassword() {

        String encoded =
                passwordService.encode(VALID_PASSWORD);

        assertFalse(
                passwordService.matches(
                        "IncorrectPassword@2026",
                        encoded
                )
        );
    }

    @Test
    @DisplayName("Should generate different salted hashes")
    void shouldGenerateDifferentHashes() {

        String first =
                passwordService.encode(VALID_PASSWORD);

        String second =
                passwordService.encode(VALID_PASSWORD);

        assertNotEquals(first, second);

        assertTrue(
                passwordService.matches(
                        VALID_PASSWORD,
                        first
                )
        );

        assertTrue(
                passwordService.matches(
                        VALID_PASSWORD,
                        second
                )
        );
    }

    @Test
    @DisplayName("Should reject null passwords")
    void shouldRejectNullPassword() {

        assertThrows(
                BadRequestException.class,
                () -> passwordService.encode(null)
        );
    }

    @Test
    @DisplayName("Should reject empty passwords")
    void shouldRejectEmptyPassword() {

        assertThrows(
                BadRequestException.class,
                () -> passwordService.encode("")
        );
    }

    @Test
    @DisplayName("Should reject blank passwords")
    void shouldRejectBlankPassword() {

        assertThrows(
                BadRequestException.class,
                () -> passwordService.encode("            ")
        );
    }

    @Test
    @DisplayName("Should reject short passwords")
    void shouldRejectShortPassword() {

        assertThrows(
                BadRequestException.class,
                () -> passwordService.encode("Short@123")
        );
    }

    @Test
    @DisplayName("Should accept minimum password length")
    void shouldAcceptMinimumLength() {

        assertDoesNotThrow(
                () -> passwordService
                        .validateNewPassword("Abcdefgh@123")
        );
    }

    @Test
    @DisplayName("Should accept passwords of exactly 72 bytes")
    void shouldAcceptMaximumLength() {

        String password = "A".repeat(72);

        assertDoesNotThrow(
                () -> passwordService.encode(password)
        );
    }

    @Test
    @DisplayName("Should reject passwords exceeding 72 bytes")
    void shouldRejectOversizedPassword() {

        String password = "A".repeat(73);

        assertThrows(
                BadRequestException.class,
                () -> passwordService.encode(password)
        );
    }

    @Test
    @DisplayName("Should reject oversized multibyte passwords")
    void shouldRejectOversizedUnicodePassword() {

        String password = "é".repeat(37);

        assertThrows(
                BadRequestException.class,
                () -> passwordService.encode(password)
        );
    }

    @Test
    @DisplayName("Should accept valid Unicode passwords")
    void shouldAcceptUnicodePassword() {

        String password = "é".repeat(12);

        String encoded =
                passwordService.encode(password);

        assertTrue(
                passwordService.matches(
                        password,
                        encoded
                )
        );
    }

    @Test
    @DisplayName("Should reject passwords containing null characters")
    void shouldRejectNullCharacter() {

        assertThrows(
                BadRequestException.class,
                () -> passwordService.encode(
                        "Attendance\0Password"
                )
        );
    }

    @Test
    @DisplayName("Should reject malformed Unicode")
    void shouldRejectMalformedUnicode() {

        String password =
                "AttendancePassword\uD800";

        assertThrows(
                BadRequestException.class,
                () -> passwordService.encode(password)
        );
    }

    @Test
    @DisplayName("Should not match null raw password")
    void shouldNotMatchNullRawPassword() {

        String encoded =
                passwordService.encode(VALID_PASSWORD);

        assertFalse(
                passwordService.matches(
                        null,
                        encoded
                )
        );
    }

    @Test
    @DisplayName("Should not match null encoded password")
    void shouldNotMatchNullEncodedPassword() {

        assertFalse(
                passwordService.matches(
                        VALID_PASSWORD,
                        null
                )
        );
    }

    @Test
    @DisplayName("Should not match blank encoded password")
    void shouldNotMatchBlankEncodedPassword() {

        assertFalse(
                passwordService.matches(
                        VALID_PASSWORD,
                        ""
                )
        );
    }

    @Test
    @DisplayName("Should identify outdated BCrypt strength")
    void shouldIdentifyOutdatedHash() {

        String oldHash =
                new BCryptPasswordEncoder(4)
                        .encode(VALID_PASSWORD);

        PasswordService upgradedService =
                new PasswordService(
                        new BCryptPasswordEncoder(5)
                );

        assertTrue(
                upgradedService.needsUpgrade(oldHash)
        );
    }

    @Test
    @DisplayName("Should not upgrade current BCrypt strength")
    void shouldNotUpgradeCurrentHash() {

        String encoded =
                passwordService.encode(VALID_PASSWORD);

        assertFalse(
                passwordService.needsUpgrade(encoded)
        );
    }

    @Test
    @DisplayName("Should not upgrade null hash")
    void shouldNotUpgradeNullHash() {

        assertFalse(
                passwordService.needsUpgrade(null)
        );
    }

    @Test
    @DisplayName("Should not upgrade blank hash")
    void shouldNotUpgradeBlankHash() {

        assertFalse(
                passwordService.needsUpgrade("")
        );
    }

    @Test
    @DisplayName("Should reject oversized passwords during matching")
    void shouldRejectOversizedPasswordDuringMatching() {

        String encoded =
                passwordService.encode(VALID_PASSWORD);

        assertFalse(
                passwordService.matches(
                        "A".repeat(73),
                        encoded
                )
        );
    }
}