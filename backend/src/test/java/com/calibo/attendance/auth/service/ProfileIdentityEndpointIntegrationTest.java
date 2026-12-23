package com.calibo.attendance.auth.service;

import com.calibo.attendance.auth.security.CustomUserDetails;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentCaptor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "EMAIL_OTP_SECRET=nonproduction-profile-identity-test-secret"
        }
)
@ActiveProfiles("test")
class ProfileIdentityEndpointIntegrationTest {

    private static final String PASSWORD =
            "IntegrationTest@2026";

    private static final String USERNAME_PATH =
            "/api/profile/username";

    private static final String EMAIL_REQUEST_PATH =
            "/api/profile/email/request";

    private static final String EMAIL_VERIFY_PATH =
            "/api/profile/email/verify";

    @LocalServerPort
    private int port;

    @Autowired
    private UserRepository users;

    @Autowired
    private PasswordService passwords;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ObjectMapper json;

    @MockitoBean
    private OtpMailer mail;

    private HttpClient client;

    private User account;

    private final List<Long> createdUsers =
            new ArrayList<>();

    @BeforeEach
    void setUp() {

        assertEquals(
                "attendance_test_db",
                jdbc.queryForObject(
                        "SELECT current_database()",
                        String.class
                )
        );

        client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        when(mail.ready()).thenReturn(true);

        account = createAccount(Role.ADMIN);
    }

    private User createAccount(Role role) {

        String username = "identity_"
                + UUID.randomUUID()
                    .toString()
                    .replace("-", "");

        User user = users.saveAndFlush(
                new User(
                        username,
                        username + "@academy.invalid.local",
                        passwords.encode(PASSWORD),
                        "Identity Test User",
                        null,
                        role
                )
        );

        createdUsers.add(user.getId());

        return user;
    }

    @AfterEach
    void cleanUp() {

        for (Long id : createdUsers) {

            jdbc.update(
                    "DELETE FROM public.profile_email_change WHERE user_id = ?",
                    id
            );

            jdbc.update(
                    "DELETE FROM public.password_reset_tokens WHERE user_id = ?",
                    id
            );

            jdbc.update(
                    "DELETE FROM public.refresh_tokens WHERE user_id = ?",
                    id
            );

            users.deleteById(id);
        }

        createdUsers.clear();
    }

    private String token(User user) {

        User current = users.findById(user.getId())
                .orElseThrow();

        return jwtService.generateAccessToken(
                new CustomUserDetails(current)
        );
    }

    private HttpResponse<String> send(
            String method,
            String path,
            Map<String, String> body,
            String token) throws Exception {

        var builder = HttpRequest.newBuilder(
                URI.create(
                        "http://localhost:" + port + path
                )
        ).timeout(Duration.ofSeconds(20));

        if (token != null) {
            builder.header(
                    "Authorization",
                    "Bearer " + token
            );
        }

        if (body == null) {

            builder.method(
                    method,
                    HttpRequest.BodyPublishers.noBody()
            );

        } else {

            builder.header(
                    "Content-Type",
                    "application/json"
            );

            builder.method(
                    method,
                    HttpRequest.BodyPublishers.ofString(
                            json.writeValueAsString(body)
                    )
            );
        }

        var response = client.send(
            builder.build(),
            HttpResponse.BodyHandlers.ofString()
    );

    if (response.statusCode() >= 400) {
        System.out.println(
            method + " " + path
            + " | Status: " + response.statusCode()
            + " | Response: " + response.body()
    );
}

return response;
    }

    private String newEmail() {

        return "updated_"
                + UUID.randomUUID()
                    .toString()
                    .replace("-", "")
                + "@academy.invalid.local";
    }

    private HttpResponse<String> changeUsername(
            String username,
            String password,
            String token) throws Exception {

        return send(
                "PUT",
                USERNAME_PATH,
                Map.of(
                        "username", username,
                        "currentPassword", password
                ),
                token
        );
    }

    private HttpResponse<String> requestEmail(
            String email,
            String password,
            String token) throws Exception {

        return send(
                "POST",
                EMAIL_REQUEST_PATH,
                Map.of(
                        "email", email,
                        "currentPassword", password
                ),
                token
        );
    }

    private HttpResponse<String> verifyEmail(
            String email,
            String code,
            String token) throws Exception {

        return send(
                "PUT",
                EMAIL_VERIFY_PATH,
                Map.of(
                        "email", email,
                        "code", code
                ),
                token
        );
    }

    private String captureCode(String email) {

        var message = ArgumentCaptor.forClass(
                String.class
        );

        verify(mail).sendMessage(
                eq(email),
                eq("Verify your new Calibo email address"),
                message.capture(),
                isNull()
        );

        var matcher = java.util.regex.Pattern
                .compile("\\b[0-9]{6}\\b")
                .matcher(message.getValue());

        assertTrue(matcher.find());

        return matcher.group();
    }

    private User reload() {

        return users.findById(account.getId())
                .orElseThrow();
    }

    @Test
    void rejectsUnauthenticatedIdentityRequests()
            throws Exception {

        assertEquals(
                401,
                changeUsername(
                        "new_username",
                        PASSWORD,
                        null
                ).statusCode()
        );

        assertEquals(
                401,
                requestEmail(
                        newEmail(),
                        PASSWORD,
                        null
                ).statusCode()
        );

        assertEquals(
                401,
                verifyEmail(
                        newEmail(),
                        "123456",
                        null
                ).statusCode()
        );
    }

    @Test
    void rejectsIncorrectUsernamePassword()
            throws Exception {

        String original = account.getUsername();

        var response = changeUsername(
                original + "_new",
                "IncorrectPassword@2026",
                token(account)
        );

        assertEquals(400, response.statusCode());

        assertEquals(
                original,
                reload().getUsername()
        );
    }

    @Test
    void rejectsDuplicateUsername()
            throws Exception {

        User other = createAccount(Role.ADMIN);

        var response = changeUsername(
                other.getUsername(),
                PASSWORD,
                token(account)
        );

        assertEquals(409, response.statusCode());

        assertEquals(
                account.getUsername(),
                reload().getUsername()
        );
    }

    @Test
    void rejectsInvalidUsernameFormat()
            throws Exception {

        var response = changeUsername(
                "invalid username!",
                PASSWORD,
                token(account)
        );

        assertEquals(400, response.statusCode());
    }

    @Test
    void usernameChangeInvalidatesOldJwt()
            throws Exception {

        String oldToken = token(account);

        long oldVersion =
                account.getSecurityVersion();

        String username =
                account.getUsername() + "_updated";

        assertEquals(
                200,
                changeUsername(
                        username,
                        PASSWORD,
                        oldToken
                ).statusCode()
        );

        User updated = reload();

        assertEquals(
                username,
                updated.getUsername()
        );

        assertEquals(
                oldVersion + 1,
                updated.getSecurityVersion()
        );

        assertEquals(
                401,
                send(
                        "GET",
                        "/api/profile",
                        null,
                        oldToken
                ).statusCode()
        );

        assertEquals(
                200,
                send(
                        "GET",
                        "/api/profile",
                        null,
                        token(updated)
                ).statusCode()
        );
    }

    @Test
    void rejectsIncorrectEmailChangePassword()
            throws Exception {

        assertEquals(
                400,
                requestEmail(
                        newEmail(),
                        "IncorrectPassword@2026",
                        token(account)
                ).statusCode()
        );

        verify(mail, never()).sendMessage(
                anyString(),
                anyString(),
                anyString(),
                nullable(String.class)
        );
    }

    @Test
    void rejectsDuplicateEmail()
            throws Exception {

        User other = createAccount(Role.ADMIN);

        assertEquals(
                409,
                requestEmail(
                        other.getEmail(),
                        PASSWORD,
                        token(account)
                ).statusCode()
        );
    }

    @Test
    void rejectsVerificationWithoutChallenge()
            throws Exception {

        assertEquals(
                400,
                verifyEmail(
                        newEmail(),
                        "123456",
                        token(account)
                ).statusCode()
        );

        assertEquals(
                account.getEmail(),
                reload().getEmail()
        );
    }

    @Test
    void verifiedEmailChangeInvalidatesOldJwt()
            throws Exception {

        String email = newEmail();

        String oldToken = token(account);

        long oldVersion =
                account.getSecurityVersion();

        assertEquals(
                200,
                requestEmail(
                        email,
                        PASSWORD,
                        oldToken
                ).statusCode()
        );

        // Requesting an OTP must not change the account.
        assertEquals(
                account.getEmail(),
                reload().getEmail()
        );

        String code = captureCode(email);

        assertEquals(
                200,
                verifyEmail(
                        email,
                        code,
                        oldToken
                ).statusCode()
        );

        User updated = reload();

        assertEquals(email, updated.getEmail());

        assertTrue(updated.hasVerifiedEmail());

        assertFalse(updated.emailLoginEnabled());

        assertEquals(
                oldVersion + 1,
                updated.getSecurityVersion()
        );

        assertEquals(
                401,
                send(
                        "GET",
                        "/api/profile",
                        null,
                        oldToken
                ).statusCode()
        );

        assertEquals(
                200,
                send(
                        "GET",
                        "/api/profile",
                        null,
                        token(updated)
                ).statusCode()
        );

        assertEquals(
                400,
                verifyEmail(
                        email,
                        code,
                        token(updated)
                ).statusCode()
        );
    }

    @Test
    void rejectsExpiredEmailCode()
            throws Exception {

        String email = newEmail();

        String accessToken = token(account);

        assertEquals(
                200,
                requestEmail(
                        email,
                        PASSWORD,
                        accessToken
                ).statusCode()
        );

        String code = captureCode(email);

        jdbc.update(
                """
                UPDATE public.profile_email_change
                SET issued_at =
                    clock_timestamp() - interval '6 minutes'
                WHERE user_id = ?
                """,
                account.getId()
        );

        assertEquals(
                400,
                verifyEmail(
                        email,
                        code,
                        accessToken
                ).statusCode()
        );

        assertEquals(
                account.getEmail(),
                reload().getEmail()
        );
    }

    @Test
    void rejectsCorrectCodeAfterFiveFailedAttempts()
            throws Exception {

        String email = newEmail();

        String accessToken = token(account);

        assertEquals(
                200,
                requestEmail(
                        email,
                        PASSWORD,
                        accessToken
                ).statusCode()
        );

        String correctCode = captureCode(email);

        String wrongCode =
                correctCode.equals("000000")
                        ? "111111"
                        : "000000";

        for (int i = 0; i < 5; i++) {

            assertEquals(
                    400,
                    verifyEmail(
                            email,
                            wrongCode,
                            accessToken
                    ).statusCode()
            );
        }

        assertEquals(
                5,
                jdbc.queryForObject(
                        """
                        SELECT attempts
                        FROM public.profile_email_change
                        WHERE user_id = ?
                        """,
                        Integer.class,
                        account.getId()
                )
        );

        assertEquals(
                400,
                verifyEmail(
                        email,
                        correctCode,
                        accessToken
                ).statusCode()
        );

        assertEquals(
                account.getEmail(),
                reload().getEmail()
        );
    }

    @Test
    void rejectsImmediateRepeatedEmailRequest()
            throws Exception {

        String email = newEmail();

        String accessToken = token(account);

        assertEquals(
                200,
                requestEmail(
                        email,
                        PASSWORD,
                        accessToken
                ).statusCode()
        );

        assertEquals(
                400,
                requestEmail(
                        email,
                        PASSWORD,
                        accessToken
                ).statusCode()
        );

        verify(mail, times(1)).sendMessage(
                eq(email),
                anyString(),
                anyString(),
                isNull()
        );
    }
}
