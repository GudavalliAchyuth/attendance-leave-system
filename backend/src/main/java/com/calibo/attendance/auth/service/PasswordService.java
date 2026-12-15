package com.calibo.attendance.auth.service;

import com.calibo.attendance.common.exception.BadRequestException;
import com.calibo.attendance.common.validation.validator.PasswordValidator;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

@Service
public class PasswordService {

    private static final int MAX_PASSWORD_BYTES = 72;

    private final PasswordEncoder passwordEncoder;

    private final PasswordValidator passwordValidator =
            new PasswordValidator();

    public PasswordService(
            PasswordEncoder passwordEncoder) {

        this.passwordEncoder = Objects.requireNonNull(
                passwordEncoder,
                "Password encoder is required"
        );
    }

    /**
     * Validates and securely hashes a new password.
     */
    public String encode(String rawPassword) {

        validateNewPassword(rawPassword);

        return passwordEncoder.encode(rawPassword);
    }

    /**
     * Verifies a password against its stored hash.
     */
    public boolean matches(
            String rawPassword,
            String encodedPassword) {

        if (!isSupportedPassword(rawPassword)
                || encodedPassword == null
                || encodedPassword.isBlank()) {

            return false;
        }

        return passwordEncoder.matches(
                rawPassword,
                encodedPassword
        );
    }

    /**
     * Determines whether a stored password hash
     * should be upgraded to the current strength.
     */
    public boolean needsUpgrade(
            String encodedPassword) {

        if (encodedPassword == null
                || encodedPassword.isBlank()) {

            return false;
        }

        return passwordEncoder.upgradeEncoding(
                encodedPassword
        );
    }

    /**
     * Validates a newly created or changed password.
     */
    public void validateNewPassword(
            String rawPassword) {

        if (!isSupportedPassword(rawPassword)
                || !passwordValidator.isValid(
                        rawPassword,
                        null
                )) {

            throw new BadRequestException(
                    "Password must contain at least 12 characters "
                    + "and must not exceed 72 UTF-8 bytes"
            );
        }
    }

    /**
     * Checks whether the password can be safely
     * processed by BCrypt.
     */
    private boolean isSupportedPassword(
            String rawPassword) {

        if (rawPassword == null
                || rawPassword.isBlank()
                || rawPassword.indexOf('\0') >= 0) {

            return false;
        }

        if (!StandardCharsets.UTF_8
                .newEncoder()
                .canEncode(rawPassword)) {

            return false;
        }

        return rawPassword.getBytes(
                StandardCharsets.UTF_8
        ).length <= MAX_PASSWORD_BYTES;
    }
}