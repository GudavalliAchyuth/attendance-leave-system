package com.calibo.attendance.common.validation.validator;

import com.calibo.attendance.common.validation.annotation.ValidPassword;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.nio.charset.StandardCharsets;

public class PasswordValidator
        implements ConstraintValidator<ValidPassword, String> {

    private static final int MIN_CHARACTERS = 12;

    private static final int MAX_UTF8_BYTES = 72;

    @Override
    public boolean isValid(
            String password,
            ConstraintValidatorContext context
    ) {

        if (password == null) {
            return true;
        }

        if (password.isBlank()) {
            return false;
        }

        if (password.indexOf('\0') >= 0) {
            return false;
        }

        if (!StandardCharsets.UTF_8
                .newEncoder()
                .canEncode(password)) {
            return false;
        }

        int characterCount = password.codePointCount(
                0,
                password.length()
        );

        int byteCount = password
                .getBytes(StandardCharsets.UTF_8)
                .length;

        return characterCount >= MIN_CHARACTERS
                && byteCount <= MAX_UTF8_BYTES;
    }
}