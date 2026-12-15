package com.calibo.attendance.mapper;

import com.calibo.attendance.auth.dto.*;
import com.calibo.attendance.auth.mapper.AuthMapper;
import com.calibo.attendance.common.enums.*;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.learner.mapper.LearnerMapper;
import com.calibo.attendance.trainer.entity.Trainer;
import com.calibo.attendance.trainer.mapper.TrainerMapper;
import com.calibo.attendance.leave.entity.LeaveApplication;
import com.calibo.attendance.leave.mapper.LeaveMapper;
import com.calibo.attendance.user.dto.CreateUserRequest;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.mapper.UserMapper;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class SensitiveDataSerializationTest {

    private static final String PASSWORD =
            "SecretPassword123";

    private static final String PASSWORD_HASH =
            "confidential-password-hash";

    private static final String REFRESH_TOKEN =
            "confidential-refresh-token";

    private static final String RESET_TOKEN =
            "confidential-reset-token";

    private static final String ACCESS_TOKEN =
            "confidential-access-token";

    private static final String DOCUMENT_KEY =
            "private-storage-document-key";

    private final JsonMapper jsonMapper =
            JsonMapper.builder().build();

    private final UserMapper userMapper =
            new UserMapper();

    private final AuthMapper authMapper =
            new AuthMapper();

    private final LearnerMapper learnerMapper =
            new LearnerMapper(userMapper);

    private final TrainerMapper trainerMapper =
            new TrainerMapper(userMapper);

    private final LeaveMapper leaveMapper =
            new LeaveMapper(learnerMapper);

    private User user(Role role) {

        return new User(
                "test_user",
                "test@example.com",
                PASSWORD_HASH,
                "Test User",
                null,
                role
        );
    }

    private JsonNode json(Object response) {

        return jsonMapper.readTree(
                jsonMapper.writeValueAsString(response)
        );
    }

    private void assertSecretExcluded(
            Object response,
            String secret
    ) {

        String serialized =
                jsonMapper.writeValueAsString(response);

        assertFalse(
                serialized.contains(secret),
                "Sensitive value exposed in JSON"
        );
    }

    @Test
    void userResponseDoesNotExposePasswordHash() {

        var response = userMapper.toResponse(
                user(Role.ADMIN)
        );

        assertFalse(json(response).has("passwordHash"));

        assertSecretExcluded(
                response,
                PASSWORD_HASH
        );
    }

    @Test
    void userResponseDoesNotExposePasswordField() {

        var response = userMapper.toResponse(
                user(Role.ADMIN)
        );

        assertFalse(json(response).has("password"));
    }

    @Test
    void userResponseContainsExpectedPublicFields() {

        var response = userMapper.toResponse(
                user(Role.ADMIN)
        );

        JsonNode node = json(response);

        assertEquals(
                "test_user",
                node.get("username").stringValue()
        );

        assertEquals(
                "ADMIN",
                node.get("role").stringValue()
        );
    }

    @Test
    void authenticatedUserDoesNotExposePasswordHash() {

        var response = authMapper.toAuthenticatedUser(
                user(Role.LEARNER),
                1L,
                null
        );

        assertFalse(json(response).has("passwordHash"));

        assertSecretExcluded(
                response,
                PASSWORD_HASH
        );
    }

    @Test
    void loginResponseContainsIntendedAccessToken() {

        var authenticatedUser =
                authMapper.toAuthenticatedUser(
                        user(Role.ADMIN),
                        null,
                        null
                );

        var response = authMapper.toLoginResponse(
                ACCESS_TOKEN,
                900,
                authenticatedUser
        );

        assertEquals(
                ACCESS_TOKEN,
                json(response).get("accessToken").stringValue()
        );
    }

    @Test
    void loginResponseDoesNotExposeRefreshToken() {

        var authenticatedUser =
                authMapper.toAuthenticatedUser(
                        user(Role.ADMIN),
                        null,
                        null
                );

        var response = authMapper.toLoginResponse(
                ACCESS_TOKEN,
                900,
                authenticatedUser
        );

        assertFalse(json(response).has("refreshToken"));
        assertFalse(json(response).has("refreshTokenHash"));

        assertSecretExcluded(
                response,
                PASSWORD_HASH
        );
    }

    @Test
    void tokenResponseDoesNotExposeRefreshToken() {

        var response = authMapper.toTokenResponse(
                ACCESS_TOKEN,
                900
        );

        assertFalse(json(response).has("refreshToken"));
        assertFalse(json(response).has("refreshTokenHash"));
    }

    @Test
    void learnerResponseDoesNotExposePasswordHash() {

        Learner learner = new Learner(
                user(Role.LEARNER),
                "LRN001",
                "Test Institution",
                LocalDate.of(2026, 12, 1)
        );

        var response = learnerMapper.toResponse(
                learner,
                null
        );

        assertFalse(
                json(response).get("user").has("passwordHash")
        );

        assertSecretExcluded(
                response,
                PASSWORD_HASH
        );
    }

    @Test
    void learnerSummaryDoesNotExposeContactInformation() {

        Learner learner = new Learner(
                user(Role.LEARNER),
                "LRN001",
                null,
                LocalDate.of(2026, 12, 1)
        );

        JsonNode node = json(
                learnerMapper.toSummary(learner)
        );

        assertFalse(node.has("email"));
        assertFalse(node.has("phone"));
        assertFalse(node.has("passwordHash"));
    }

    @Test
    void trainerResponseDoesNotExposePasswordHash() {

        Trainer trainer = new Trainer(
                user(Role.TRAINER),
                "TRN001",
                "Java",
                LocalDate.of(2026, 12, 1)
        );

        var response = trainerMapper.toResponse(
                trainer,
                null
        );

        assertSecretExcluded(
                response,
                PASSWORD_HASH
        );
    }

    @Test
    void trainerSummaryDoesNotExposePasswordHash() {

        Trainer trainer = new Trainer(
                user(Role.TRAINER),
                "TRN001",
                "Java",
                null
        );

        assertSecretExcluded(
                trainerMapper.toSummary(trainer),
                PASSWORD_HASH
        );
    }

    @Test
    void leaveResponseDoesNotExposeDocumentKey() {

        LocalDate date =
                LocalDate.of(2026, 12, 21);

        Learner learner = new Learner(
                user(Role.LEARNER),
                "LRN001",
                null,
                date
        );

        LeaveApplication application =
                new LeaveApplication(
                        learner,
                        LeaveType.FULL_DAY,
                        date,
                        date,
                        "Personal reason",
                        DOCUMENT_KEY
                );

        var response = leaveMapper.toResponse(
                application,
                null,
                BigDecimal.ONE,
                true
        );

        JsonNode node = json(response);

        assertFalse(node.has("documentKey"));

        assertTrue(
                node.get("supportingDocumentAvailable")
                        .booleanValue()
        );

        assertSecretExcluded(
                response,
                DOCUMENT_KEY
        );
    }

    @Test
    void loginRequestToStringRedactsPassword() {

        LoginRequest request = new LoginRequest(
                "test_user",
                PASSWORD
        );

        assertFalse(
                request.toString().contains(PASSWORD)
        );
    }

    @Test
    void createUserRequestToStringRedactsPassword() {

        CreateUserRequest request =
                new CreateUserRequest(
                        "test_user",
                        "test@example.com",
                        PASSWORD,
                        "Test User",
                        null
                );

        assertFalse(
                request.toString().contains(PASSWORD)
        );
    }

    @Test
    void refreshRequestToStringRedactsToken() {

        RefreshTokenRequest request =
                new RefreshTokenRequest(REFRESH_TOKEN);

        assertFalse(
                request.toString().contains(REFRESH_TOKEN)
        );
    }

    @Test
    void logoutRequestToStringRedactsToken() {

        LogoutRequest request =
                new LogoutRequest(REFRESH_TOKEN);

        assertFalse(
                request.toString().contains(REFRESH_TOKEN)
        );
    }

    @Test
    void resetRequestToStringRedactsCredentials() {

        ResetPasswordRequest request =
                new ResetPasswordRequest(
                        RESET_TOKEN,
                        PASSWORD,
                        PASSWORD
                );

        String value = request.toString();

        assertFalse(value.contains(RESET_TOKEN));
        assertFalse(value.contains(PASSWORD));
    }

    @Test
    void changePasswordRequestToStringRedactsCredentials() {

        ChangePasswordRequest request =
                new ChangePasswordRequest(
                        "OldSecretPassword123",
                        PASSWORD,
                        PASSWORD
                );

        String value = request.toString();

        assertFalse(
                value.contains("OldSecretPassword123")
        );

        assertFalse(value.contains(PASSWORD));
    }

    @Test
    void loginResponseToStringRedactsAccessToken() {

        var user = authMapper.toAuthenticatedUser(
                user(Role.ADMIN),
                null,
                null
        );

        var response = authMapper.toLoginResponse(
                ACCESS_TOKEN,
                900,
                user
        );

        assertFalse(
                response.toString().contains(ACCESS_TOKEN)
        );
    }

    @Test
    void tokenResponseToStringRedactsAccessToken() {

        var response = authMapper.toTokenResponse(
                ACCESS_TOKEN,
                900
        );

        assertFalse(
                response.toString().contains(ACCESS_TOKEN)
        );
    }
}