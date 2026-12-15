package com.calibo.attendance.validation;

import com.calibo.attendance.auth.dto.*;
import com.calibo.attendance.user.dto.*;
import com.calibo.attendance.learner.dto.CreateLearnerRequest;
import com.calibo.attendance.trainer.dto.CreateTrainerRequest;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class AuthUserDtoValidationTest {

    private static ValidatorFactory factory;

    private static Validator validator;

    private static final String PASSWORD =
            "ExamplePassword123";

    @BeforeAll
    static void setup() {

        factory = Validation.buildDefaultValidatorFactory();

        validator = factory.getValidator();
    }

    @AfterAll
    static void cleanup() {

        factory.close();
    }

    private void assertValid(Object request) {

        assertTrue(
                validator.validate(request).isEmpty()
        );
    }

    private void assertInvalid(Object request) {

        assertFalse(
                validator.validate(request).isEmpty()
        );
    }

    private CreateUserRequest validUser() {

        return new CreateUserRequest(
                "test_user",
                "test@example.com",
                PASSWORD,
                "Test User",
                "+919876543210"
        );
    }

    @Test
    void acceptsValidLogin() {

        assertValid(new LoginRequest(
                "test_user", PASSWORD
        ));
    }

    @Test
    void rejectsBlankLoginIdentifier() {

        assertInvalid(new LoginRequest(
                "", PASSWORD
        ));
    }

    @Test
    void rejectsBlankLoginPassword() {

        assertInvalid(new LoginRequest(
                "test_user", ""
        ));
    }

    @Test
    void rejectsOversizedLoginPassword() {

        assertInvalid(new LoginRequest(
                "test_user", "a".repeat(129)
        ));
    }

    @Test
    void acceptsValidUserCreation() {

        assertValid(validUser());
    }

    @Test
    void rejectsInvalidUsername() {

        assertInvalid(new CreateUserRequest(
                "invalid username",
                "test@example.com",
                PASSWORD,
                "Test User",
                null
        ));
    }

    @Test
    void rejectsShortUsername() {

        assertInvalid(new CreateUserRequest(
                "ab",
                "test@example.com",
                PASSWORD,
                "Test User",
                null
        ));
    }

    @Test
    void rejectsInvalidEmail() {

        assertInvalid(new CreateUserRequest(
                "test_user",
                "invalid-email",
                PASSWORD,
                "Test User",
                null
        ));
    }

    @Test
    void rejectsShortNewPassword() {

        assertInvalid(new CreateUserRequest(
                "test_user",
                "test@example.com",
                "abc",
                "Test User",
                null
        ));
    }

    @Test
    void rejectsOversizedBcryptPassword() {

        assertInvalid(new CreateUserRequest(
                "test_user",
                "test@example.com",
                "a".repeat(73),
                "Test User",
                null
        ));
    }

    @Test
    void rejectsBlankFullName() {

        assertInvalid(new CreateUserRequest(
                "test_user",
                "test@example.com",
                PASSWORD,
                "",
                null
        ));
    }

    @Test
    void acceptsOptionalPhone() {

        assertValid(new CreateUserRequest(
                "test_user",
                "test@example.com",
                PASSWORD,
                "Test User",
                null
        ));
    }

    @Test
    void rejectsInvalidPhone() {

        assertInvalid(new CreateUserRequest(
                "test_user",
                "test@example.com",
                PASSWORD,
                "Test User",
                "invalid-phone"
        ));
    }

    @Test
    void acceptsValidProfileUpdate() {

        assertValid(new UpdateProfileRequest(
                "Updated Name",
                "+919876543210"
        ));
    }

    @Test
    void rejectsBlankProfileName() {

        assertInvalid(new UpdateProfileRequest(
                "", null
        ));
    }

    @Test
    void acceptsAccountDeactivation() {

        assertValid(
                new UpdateAccountStatusRequest(false)
        );
    }

    @Test
    void rejectsMissingAccountStatus() {

        assertInvalid(
                new UpdateAccountStatusRequest(null)
        );
    }

    @Test
    void acceptsForgotPasswordRequest() {

        assertValid(new ForgotPasswordRequest(
                "test@example.com"
        ));
    }

    @Test
    void rejectsInvalidForgotPasswordEmail() {

        assertInvalid(new ForgotPasswordRequest(
                "invalid-email"
        ));
    }

    @Test
    void acceptsPasswordReset() {

        assertValid(new ResetPasswordRequest(
                "test-reset-token",
                PASSWORD,
                PASSWORD
        ));
    }

    @Test
    void rejectsMismatchedResetPasswords() {

        assertInvalid(new ResetPasswordRequest(
                "test-reset-token",
                PASSWORD,
                "DifferentPassword123"
        ));
    }

    @Test
    void rejectsMissingResetToken() {

        assertInvalid(new ResetPasswordRequest(
                null,
                PASSWORD,
                PASSWORD
        ));
    }

    @Test
    void acceptsPasswordChange() {

        assertValid(new ChangePasswordRequest(
                "OldPassword123",
                PASSWORD,
                PASSWORD
        ));
    }

    @Test
    void rejectsUnchangedPassword() {

        assertInvalid(new ChangePasswordRequest(
                PASSWORD,
                PASSWORD,
                PASSWORD
        ));
    }

    @Test
    void rejectsMismatchedChangePasswords() {

        assertInvalid(new ChangePasswordRequest(
                "OldPassword123",
                PASSWORD,
                "DifferentPassword123"
        ));
    }

    @Test
    void acceptsValidLearnerRequest() {

        assertValid(new CreateLearnerRequest(
                validUser(),
                "LRN001",
                "Test Institution",
                LocalDate.of(2026, 12, 1)
        ));
    }

    @Test
    void rejectsMissingNestedLearnerUser() {

        assertInvalid(new CreateLearnerRequest(
                null,
                "LRN001",
                "Test Institution",
                LocalDate.of(2026, 12, 1)
        ));
    }

    @Test
    void validatesNestedLearnerUser() {

        CreateUserRequest invalidUser =
                new CreateUserRequest(
                        "",
                        "invalid-email",
                        "abc",
                        "",
                        null
                );

        assertInvalid(new CreateLearnerRequest(
                invalidUser,
                "LRN001",
                "Test Institution",
                LocalDate.of(2026, 12, 1)
        ));
    }

    @Test
    void acceptsValidTrainerRequest() {

        assertValid(new CreateTrainerRequest(
                validUser(),
                "TRN001",
                "Java",
                LocalDate.of(2026, 12, 1)
        ));
    }

    @Test
    void rejectsMissingTrainerCode() {

        assertInvalid(new CreateTrainerRequest(
                validUser(),
                "",
                "Java",
                null
        ));
    }

    @Test
    void acceptsValidRefreshTokenRequest() {

        assertValid(new RefreshTokenRequest(
                "test-refresh-token"
        ));
    }

    @Test
    void rejectsBlankRefreshToken() {

        assertInvalid(new RefreshTokenRequest(""));
    }

    @Test
    void acceptsLogoutWithoutRefreshToken() {

        assertValid(new LogoutRequest(null));
    }

    @Test
    void rejectsOversizedLogoutToken() {

        assertInvalid(new LogoutRequest(
                "a".repeat(513)
        ));
    }
}