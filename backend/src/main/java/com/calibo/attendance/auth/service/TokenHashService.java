package com.calibo.attendance.auth.service;

import com.calibo.attendance.common.exception.UnauthorizedException;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Objects;

@Service
public class TokenHashService {

    private static final String HASH_ALGORITHM =
            "SHA-256";

    private final SecureTokenService secureTokenService;

    public TokenHashService(
            SecureTokenService secureTokenService) {

        this.secureTokenService =
                Objects.requireNonNull(
                        secureTokenService
                );
    }

    /**
     * Converts a valid opaque token into
     * a SHA-256 hexadecimal hash.
     */
    public String hashToken(String rawToken) {

        if (!secureTokenService.isValidTokenFormat(
                rawToken
        )) {

            throw new UnauthorizedException(
                    "Invalid or expired token"
            );
        }

        byte[] tokenBytes = rawToken.getBytes(
                StandardCharsets.UTF_8
        );

        byte[] hashBytes = null;

        try {

            MessageDigest messageDigest =
                    MessageDigest.getInstance(
                            HASH_ALGORITHM
                    );

            hashBytes = messageDigest.digest(
                    tokenBytes
            );

            return HexFormat.of()
                    .formatHex(hashBytes);

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "Required token hashing algorithm is unavailable",
                    exception
            );

        } finally {

            Arrays.fill(
                    tokenBytes,
                    (byte) 0
            );

            if (hashBytes != null) {

                Arrays.fill(
                        hashBytes,
                        (byte) 0
                );
            }
        }
    }
}