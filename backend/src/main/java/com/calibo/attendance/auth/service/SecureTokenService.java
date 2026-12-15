package com.calibo.attendance.auth.service;

import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.Objects;
import java.util.regex.Pattern;

@Service
public class SecureTokenService {

    private static final int TOKEN_BYTES = 32;

    private static final int TOKEN_LENGTH = 43;

    private static final Pattern TOKEN_PATTERN =
            Pattern.compile("^[A-Za-z0-9_-]{43}$");

    private final SecureRandom secureRandom;

    public SecureTokenService(
            SecureRandom secureRandom) {

        this.secureRandom = Objects.requireNonNull(
                secureRandom,
                "Secure random generator is required"
        );
    }

    /**
     * Generates a cryptographically secure
     * 256-bit opaque token.
     */
    public String generateToken() {

        byte[] randomBytes =
                new byte[TOKEN_BYTES];

        try {

            secureRandom.nextBytes(randomBytes);

            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(randomBytes);

        } finally {

            Arrays.fill(
                    randomBytes,
                    (byte) 0
            );
        }
    }

    /**
     * Validates the expected opaque token format.
     */
    public boolean isValidTokenFormat(
            String token) {

        if (token == null
                || token.length() != TOKEN_LENGTH
                || !TOKEN_PATTERN.matcher(token).matches()) {

            return false;
        }

        byte[] decoded = null;

        try {

            decoded = Base64.getUrlDecoder()
                    .decode(token);

            return decoded.length == TOKEN_BYTES
                    && Base64.getUrlEncoder()
                            .withoutPadding()
                            .encodeToString(decoded)
                            .equals(token);

        } catch (IllegalArgumentException exception) {

            return false;

        } finally {

            if (decoded != null) {

                Arrays.fill(
                        decoded,
                        (byte) 0
                );
            }
        }
    }
}