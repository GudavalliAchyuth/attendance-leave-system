package com.calibo.attendance.integration;

import com.calibo.attendance.auth.security.CustomUserDetails;
import com.calibo.attendance.auth.service.JwtService;
import com.calibo.attendance.auth.service.PasswordService;

import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.test.context.ActiveProfiles;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.HttpCookie;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import java.time.Duration;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
@ActiveProfiles("test")
@Import(AuthenticationSecurityIntegrationTest.TestSecurityController.class)
class AuthenticationSecurityIntegrationTest {

    private static final String PASSWORD =
            "IntegrationTest@2026";

    private static final String REFRESH_COOKIE =
            "attendance_test_refresh";

    private static final String CSRF_COOKIE =
            "attendance_csrf";

    private static final String CSRF_HEADER =
            "X-XSRF-TOKEN";

    private static final String ALLOWED_ORIGIN =
            "http://localhost:5173";

    private static final String DISALLOWED_ORIGIN =
            "https://untrusted.example.com";

    private static final String PROTECTED_PATH =
            "/api/test-security/protected";

    private static final String ADMIN_PATH =
            "/api/test-security/admin";

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordService passwordService;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    private HttpClient client;

    private Long userId;

    private String username;

    private User testUser;

    private boolean databaseVerified;

    @BeforeEach
    void setUp() {

        assertEquals(
                "attendance_test_db",
                jdbcTemplate.queryForObject(
                        "SELECT current_database()",
                        String.class
                )
        );

        databaseVerified = true;

        client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        username = "auth_test_"
                + UUID.randomUUID().toString()
                        .replace("-", "");

        testUser = userRepository.saveAndFlush(
                new User(
                        username,
                        username + "@example.com",
                        passwordService.encode(PASSWORD),
                        "Authentication Test User",
                        null,
                        Role.ADMIN
                )
        );

        userId = testUser.getId();
    }

    @AfterEach
    void cleanUp() {

        if (!databaseVerified || userId == null) {
            return;
        }

        jdbcTemplate.update(
                "DELETE FROM refresh_tokens WHERE user_id = ?",
                userId
        );

        jdbcTemplate.update(
                "DELETE FROM users WHERE id = ?",
                userId
        );
    }

    private HttpResponse<String> send(
            String method,
            String path,
            String body,
            Map<String, String> headers)
            throws Exception {

        HttpRequest.Builder builder =
                HttpRequest.newBuilder(
                        URI.create(
                                "http://localhost:"
                                        + port + path
                        )
                ).timeout(Duration.ofSeconds(20));

        headers.forEach(builder::header);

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
                    HttpRequest.BodyPublishers.ofString(body)
            );
        }

        return client.send(
                builder.build(),
                HttpResponse.BodyHandlers.ofString()
        );
    }

    private JsonNode json(
            HttpResponse<String> response)
            throws Exception {

        return objectMapper.readTree(response.body());
    }

    private String cookieValue(
            HttpResponse<String> response,
            String name) {

        return response.headers()
                .allValues("Set-Cookie")
                .stream()
                .flatMap(value ->
                        HttpCookie.parse(value).stream()
                )
                .filter(cookie ->
                        name.equals(cookie.getName())
                )
                .map(HttpCookie::getValue)
                .findFirst()
                .orElseThrow();
    }

    private String cookieHeader(
            HttpResponse<String> response,
            String name) {

        return response.headers()
                .allValues("Set-Cookie")
                .stream()
                .filter(value ->
                        value.startsWith(name + "=")
                )
                .findFirst()
                .orElseThrow();
    }

    private record CsrfSession(
            String cookie,
            String token) {
    }

    private CsrfSession obtainCsrfSession()
            throws Exception {

        var response = send(
                "GET",
                "/api/auth/csrf",
                null,
                Map.of()
        );

        assertEquals(200, response.statusCode());

        return new CsrfSession(
                cookieValue(response, CSRF_COOKIE),
                json(response)
                        .get("data")
                        .get("token")
                        .stringValue()
        );
    }

    private Map<String, String> authHeaders(
            CsrfSession csrf,
            String refreshToken) {

        String cookies =
                CSRF_COOKIE + "=" + csrf.cookie();

        if (refreshToken != null) {

            cookies += "; "
                    + REFRESH_COOKIE
                    + "="
                    + refreshToken;
        }

        return Map.of(
                "Cookie", cookies,
                CSRF_HEADER, csrf.token()
        );
    }

    private HttpResponse<String> login(
            CsrfSession csrf,
            String password)
            throws Exception {

        String body =
                objectMapper.writeValueAsString(
                        Map.of(
                                "identifier", username,
                                "password", password
                        )
                );

        return send(
                "POST",
                "/api/auth/login",
                body,
                authHeaders(csrf, null)
        );
    }

    private String generateAccessToken() {

        return jwtService.generateAccessToken(
                new CustomUserDetails(testUser)
        );
    }

    private Map<String, String> bearer(String token) {

        return Map.of(
                "Authorization",
                "Bearer " + token
        );
    }

    @Test
    void shouldAllowPublicHealthEndpoint()
            throws Exception {

        var response = send(
                "GET",
                "/actuator/health",
                null,
                Map.of()
        );

        assertEquals(200, response.statusCode());

        assertEquals(
                "UP",
                json(response).get("status").stringValue()
        );
    }

    @Test
    void shouldRejectUnauthenticatedProtectedRequest()
            throws Exception {

        var response = send(
                "GET",
                PROTECTED_PATH,
                null,
                Map.of()
        );

        assertEquals(401, response.statusCode());

        assertEquals(
                "Authentication is required",
                json(response).get("message").stringValue()
        );
    }

    @Test
    void shouldRejectInvalidJwt()
            throws Exception {

        var response = send(
                "GET",
                PROTECTED_PATH,
                null,
                bearer("invalid.jwt.token")
        );

        assertEquals(401, response.statusCode());

        assertEquals(
                "Invalid or expired access token",
                json(response).get("message").stringValue()
        );
    }

    @Test
    void shouldAllowValidJwt()
            throws Exception {

        var response = send(
                "GET",
                PROTECTED_PATH,
                null,
                bearer(generateAccessToken())
        );

        assertEquals(200, response.statusCode());

        assertEquals(
                "allowed",
                json(response).get("result").stringValue()
        );
    }

    @Test
    void shouldRejectJwtAfterAccountDeactivation()
            throws Exception {

        String token = generateAccessToken();

        testUser.setActive(false);

        userRepository.saveAndFlush(testUser);

        var response = send(
                "GET",
                PROTECTED_PATH,
                null,
                bearer(token)
        );

        assertEquals(401, response.statusCode());
    }

    @Test
    void shouldAllowAdminMethodWithAdminJwt()
            throws Exception {

        var response = send(
                "GET",
                ADMIN_PATH,
                null,
                bearer(generateAccessToken())
        );

        assertEquals(200, response.statusCode());
    }

    @Test
    void shouldReturnCsrfToken()
            throws Exception {

        var response = send(
                "GET",
                "/api/auth/csrf",
                null,
                Map.of()
        );

        assertEquals(200, response.statusCode());

        JsonNode data = json(response).get("data");

        assertEquals(
                CSRF_HEADER,
                data.get("headerName").stringValue()
        );

        assertFalse(
                data.get("token").stringValue().isBlank()
        );
    }

    @Test
    void shouldReturnHttpOnlyCsrfCookie()
            throws Exception {

        var response = send(
                "GET",
                "/api/auth/csrf",
                null,
                Map.of()
        );

        String cookie = cookieHeader(
                response,
                CSRF_COOKIE
        );

        assertTrue(cookie.contains("HttpOnly"));

        assertTrue(cookie.contains("Path=/api/auth"));

        assertTrue(cookie.contains("SameSite=Strict"));
    }

    @Test
    void shouldRejectLoginWithoutCsrfToken()
            throws Exception {

        var response = send(
                "POST",
                "/api/auth/login",
                "{}",
                Map.of()
        );

        assertEquals(403, response.statusCode());

        assertEquals(
                "Missing or invalid CSRF token",
                json(response).get("message").stringValue()
        );
    }

    @Test
    void shouldRejectRefreshWithoutCsrfToken()
            throws Exception {

        var response = send(
                "POST",
                "/api/auth/refresh",
                null,
                Map.of()
        );

        assertEquals(403, response.statusCode());
    }

    @Test
    void shouldRejectLogoutWithoutCsrfToken()
            throws Exception {

        var response = send(
                "POST",
                "/api/auth/logout",
                null,
                Map.of()
        );

        assertEquals(403, response.statusCode());
    }

    @Test
    void shouldRejectIncorrectCsrfToken()
            throws Exception {

        CsrfSession csrf = obtainCsrfSession();

        var response = send(
                "POST",
                "/api/auth/login",
                "{}",
                Map.of(
                        "Cookie",
                        CSRF_COOKIE + "=" + csrf.cookie(),
                        CSRF_HEADER,
                        "incorrect-csrf-token"
                )
        );

        assertEquals(403, response.statusCode());
    }

    @Test
    void shouldLoginWithValidCredentials()
            throws Exception {

        var response = login(
                obtainCsrfSession(),
                PASSWORD
        );

        assertEquals(200, response.statusCode());

        JsonNode body = json(response);

        assertTrue(
                body.get("success").booleanValue()
        );

        assertFalse(
                body.get("data")
                        .get("accessToken")
                        .stringValue()
                        .isBlank()
        );
    }

    @Test
    void shouldRejectIncorrectPassword()
            throws Exception {

        var response = login(
                obtainCsrfSession(),
                "IncorrectPassword@2026"
        );

        assertEquals(401, response.statusCode());

        assertEquals(
                "Invalid username or password",
                json(response).get("message").stringValue()
        );
    }

    @Test
    void shouldRejectInvalidLoginRequest()
            throws Exception {

        CsrfSession csrf = obtainCsrfSession();

        var response = send(
                "POST",
                "/api/auth/login",
                "{}",
                authHeaders(csrf, null)
        );

        assertEquals(400, response.statusCode());
    }

    @Test
    void shouldSetRefreshCookieAfterLogin()
            throws Exception {

        var response = login(
                obtainCsrfSession(),
                PASSWORD
        );

        assertEquals(200, response.statusCode());

        String cookie = cookieHeader(
                response,
                REFRESH_COOKIE
        );

        assertTrue(cookie.contains("HttpOnly"));

        assertTrue(cookie.contains("SameSite=Strict"));

        assertTrue(cookie.contains("Path=/api/auth"));
    }

    @Test
    void shouldNotExposeRefreshTokenOrPasswordInJson()
            throws Exception {

        var response = login(
                obtainCsrfSession(),
                PASSWORD
        );

        assertEquals(200, response.statusCode());

        String refreshToken =
                cookieValue(response, REFRESH_COOKIE);

        assertFalse(
                response.body().contains(refreshToken)
        );

        assertFalse(
                response.body().contains(PASSWORD)
        );

        assertFalse(
                response.body().contains("passwordHash")
        );

        assertFalse(
                json(response)
                        .get("data")
                        .has("refreshToken")
        );
    }

    @Test
    void shouldPreventLoginResponseCaching()
            throws Exception {

        var response = login(
                obtainCsrfSession(),
                PASSWORD
        );

        assertEquals(200, response.statusCode());

        assertTrue(
                response.headers()
                        .firstValue("Cache-Control")
                        .orElse("")
                        .contains("no-store")
        );
    }

    @Test
    void shouldRejectRefreshWithoutRefreshCookie()
            throws Exception {

        CsrfSession csrf = obtainCsrfSession();

        var response = send(
                "POST",
                "/api/auth/refresh",
                null,
                authHeaders(csrf, null)
        );

        assertEquals(401, response.statusCode());
    }

    @Test
    void shouldRotateRefreshToken()
            throws Exception {

        CsrfSession csrf = obtainCsrfSession();

        var loginResponse = login(csrf, PASSWORD);

        assertEquals(200, loginResponse.statusCode());

        String oldToken =
                cookieValue(loginResponse, REFRESH_COOKIE);

        var refreshResponse = send(
                "POST",
                "/api/auth/refresh",
                null,
                authHeaders(csrf, oldToken)
        );

        assertEquals(200, refreshResponse.statusCode());

        String replacement =
                cookieValue(refreshResponse, REFRESH_COOKIE);

        assertNotEquals(oldToken, replacement);

        assertFalse(
                json(refreshResponse)
                        .get("data")
                        .get("accessToken")
                        .stringValue()
                        .isBlank()
        );
    }

    @Test
    void shouldRejectReusedRefreshToken()
            throws Exception {

        CsrfSession csrf = obtainCsrfSession();

        var loginResponse = login(csrf, PASSWORD);

        assertEquals(200, loginResponse.statusCode());

        String oldToken =
                cookieValue(loginResponse, REFRESH_COOKIE);

        var first = send(
                "POST",
                "/api/auth/refresh",
                null,
                authHeaders(csrf, oldToken)
        );

        assertEquals(200, first.statusCode());

        var second = send(
                "POST",
                "/api/auth/refresh",
                null,
                authHeaders(csrf, oldToken)
        );

        assertEquals(401, second.statusCode());
    }

    @Test
    void shouldLogoutAndRevokeRefreshToken()
            throws Exception {

        CsrfSession csrf = obtainCsrfSession();

        var loginResponse = login(csrf, PASSWORD);

        assertEquals(200, loginResponse.statusCode());

        String token =
                cookieValue(loginResponse, REFRESH_COOKIE);

        var logoutResponse = send(
                "POST",
                "/api/auth/logout",
                null,
                authHeaders(csrf, token)
        );

        assertEquals(200, logoutResponse.statusCode());

        assertTrue(
                cookieHeader(logoutResponse, REFRESH_COOKIE)
                        .contains("Max-Age=0")
        );

        var refreshResponse = send(
                "POST",
                "/api/auth/refresh",
                null,
                authHeaders(csrf, token)
        );

        assertEquals(401, refreshResponse.statusCode());
    }

    @Test
    void shouldAllowLogoutWithoutRefreshCookie()
            throws Exception {

        CsrfSession csrf = obtainCsrfSession();

        var response = send(
                "POST",
                "/api/auth/logout",
                null,
                authHeaders(csrf, null)
        );

        assertEquals(200, response.statusCode());
    }

    @Test
    void shouldAllowConfiguredCorsOrigin()
            throws Exception {

        var response = send(
                "OPTIONS",
                "/api/auth/login",
                null,
                Map.of(
                        "Origin", ALLOWED_ORIGIN,
                        "Access-Control-Request-Method", "POST",
                        "Access-Control-Request-Headers",
                        "Content-Type,X-XSRF-TOKEN"
                )
        );

        assertEquals(200, response.statusCode());

        assertEquals(
                ALLOWED_ORIGIN,
                response.headers()
                        .firstValue("Access-Control-Allow-Origin")
                        .orElse("")
        );

        assertEquals(
                "true",
                response.headers()
                        .firstValue(
                                "Access-Control-Allow-Credentials"
                        )
                        .orElse("")
        );
    }

    @Test
    void shouldRejectUntrustedCorsOrigin()
            throws Exception {

        var response = send(
                "OPTIONS",
                "/api/auth/login",
                null,
                Map.of(
                        "Origin", DISALLOWED_ORIGIN,
                        "Access-Control-Request-Method", "POST"
                )
        );

        assertEquals(403, response.statusCode());

        assertTrue(
                response.headers()
                        .firstValue("Access-Control-Allow-Origin")
                        .isEmpty()
        );
    }

    @Test
    void shouldRejectDisallowedCorsHeader()
            throws Exception {

        var response = send(
                "OPTIONS",
                "/api/auth/login",
                null,
                Map.of(
                        "Origin", ALLOWED_ORIGIN,
                        "Access-Control-Request-Method", "POST",
                        "Access-Control-Request-Headers",
                        "X-Untrusted-Header"
                )
        );

        assertEquals(403, response.statusCode());
    }

    @Test
    void shouldReturnSecurityHeaders()
            throws Exception {

        var response = send(
                "GET",
                PROTECTED_PATH,
                null,
                bearer(generateAccessToken())
        );

        assertEquals(200, response.statusCode());

        assertEquals(
                "DENY",
                response.headers()
                        .firstValue("X-Frame-Options")
                        .orElse("")
        );

        assertEquals(
                "nosniff",
                response.headers()
                        .firstValue("X-Content-Type-Options")
                        .orElse("")
        );
    }

    @RestController
    static class TestSecurityController {

        @GetMapping("/api/test-security/protected")
        public Map<String, String> protectedEndpoint() {

            return Map.of("result", "allowed");
        }

        @PreAuthorize("hasRole('ADMIN')")
        @GetMapping("/api/test-security/admin")
        public Map<String, String> adminEndpoint() {

            return Map.of("result", "admin-allowed");
        }
    }

    @Test
    void shouldRejectOldJwtAfterPasswordHashChange() throws Exception {
        String oldToken = generateAccessToken();
        long oldVersion = testUser.getSecurityVersion();
        testUser.setPasswordHash(passwordService.encode("NewIntegration@2026"));
        testUser = userRepository.saveAndFlush(testUser);
        assertEquals(oldVersion + 1, testUser.getSecurityVersion());
        assertEquals(401, send("GET", PROTECTED_PATH, null, bearer(oldToken)).statusCode());
        assertEquals(200, send("GET", PROTECTED_PATH, null, bearer(generateAccessToken())).statusCode());
    }

    @Test
    void shouldRejectOldJwtAfterAccountReactivation() throws Exception {
        String oldToken = generateAccessToken();
        long oldVersion = testUser.getSecurityVersion();
        testUser.setActive(false);
        testUser = userRepository.saveAndFlush(testUser);
        testUser.setActive(true);
        testUser = userRepository.saveAndFlush(testUser);
        assertEquals(oldVersion + 2, testUser.getSecurityVersion());
        assertEquals(401, send("GET", PROTECTED_PATH, null, bearer(oldToken)).statusCode());
        assertEquals(200, send("GET", PROTECTED_PATH, null, bearer(generateAccessToken())).statusCode());
    }

    @Test
    void shouldPreserveSecurityVersionAfterProfileUpdate() throws Exception {
        String token = generateAccessToken();
        long version = testUser.getSecurityVersion();
        testUser.setFullName("Updated Integration Test User");
        testUser = userRepository.saveAndFlush(testUser);
        assertEquals(version, testUser.getSecurityVersion());
        assertEquals(200, send("GET", PROTECTED_PATH, null, bearer(token)).statusCode());
    }

}
