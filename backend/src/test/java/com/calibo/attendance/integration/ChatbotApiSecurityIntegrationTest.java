package com.calibo.attendance.integration;

import com.calibo.attendance.auth.security.CustomUserDetails;
import com.calibo.attendance.auth.service.JwtService;
import com.calibo.attendance.auth.service.PasswordService;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.user.entity.User;
import com.calibo.attendance.user.repository.UserRepository;
import com.calibo.attendance.common.enums.LeaveType;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.leave.entity.LeaveApplication;

import jakarta.persistence.EntityManager;

import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import tools.jackson.databind.JsonNode;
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

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
@ActiveProfiles("test")
class ChatbotApiSecurityIntegrationTest {

    private static final String CHAT_PATH =
            "/api/chatbot/chat";

    private static final String CAPABILITIES_PATH =
            "/api/chatbot/capabilities";

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
private EntityManager entityManager;

@Autowired
private TransactionTemplate transactionTemplate;

private final List<Long> createdLearnerIds =
        new ArrayList<>();

private final List<Long> createdApplicationIds =
        new ArrayList<>();

    @Autowired
    private PasswordService passwordService;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    private HttpClient client;

    private final List<Long> createdUserIds =
            new ArrayList<>();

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
    }

@AfterEach
void cleanUp() {

    if (!databaseVerified) {
        return;
    }

    for (Long applicationId : createdApplicationIds) {

        transactionTemplate.executeWithoutResult(status -> {

            LeaveApplication application =
                    entityManager.find(
                            LeaveApplication.class,
                            applicationId
                    );

            if (application != null) {
                entityManager.remove(application);
            }
        });
    }

    for (Long learnerId : createdLearnerIds) {

        transactionTemplate.executeWithoutResult(status -> {

            Learner learner = entityManager.find(
                    Learner.class,
                    learnerId
            );

            if (learner != null) {
                entityManager.remove(learner);
            }
        });
    }

    for (Long userId : createdUserIds) {
        jdbcTemplate.update("DELETE FROM trainers WHERE user_id = ?", userId);

        jdbcTemplate.update(
                "DELETE FROM refresh_tokens WHERE user_id = ?",
                userId
        );

        jdbcTemplate.update(
                "DELETE FROM users WHERE id = ?",
                userId
        );
    }

    createdApplicationIds.clear();
    createdLearnerIds.clear();
    createdUserIds.clear();
}

    // =========================================
    // Test account creation
    // =========================================

    private User createUser(Role role) {

        String suffix = UUID.randomUUID()
                .toString()
                .replace("-", "");

        String username = "chatbot_test_" + suffix;

        User user = userRepository.saveAndFlush(
                new User(
                        username,
                        username + "@example.test",
                        passwordService.encode(
                                "IntegrationTest@2026"
                        ),
                        "Chatbot API Test User",
                        null,
                        role
                )
        );

        createdUserIds.add(user.getId());

        return user;
    }

    private String token(User user) {

        return jwtService.generateAccessToken(
                new CustomUserDetails(user)
        );
    }

    // =========================================
    // HTTP request helper
    // =========================================

    private HttpResponse<String> send(
            String method,
            String path,
            Object payload,
            String accessToken
    ) throws Exception {

        HttpRequest.Builder builder =
                HttpRequest.newBuilder(
                        URI.create(
                                "http://localhost:"
                                        + port + path
                        )
                ).timeout(Duration.ofSeconds(100));

        if (accessToken != null) {

            builder.header(
                    "Authorization",
                    "Bearer " + accessToken
            );
        }

        if (payload == null) {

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
                            objectMapper.writeValueAsString(
                                    payload
                            )
                    )
            );
        }

        return client.send(
                builder.build(),
                HttpResponse.BodyHandlers.ofString()
        );
    }

    private JsonNode json(
            HttpResponse<String> response
    ) throws Exception {

        return objectMapper.readTree(response.body());
    }

    // =========================================
    // Authentication
    // =========================================

    @Test
    void shouldRejectUnauthenticatedCapabilities()
            throws Exception {

        var response = send(
                "GET",
                CAPABILITIES_PATH,
                null,
                null
        );

        assertEquals(401, response.statusCode());
    }

    @Test
    void shouldRejectUnauthenticatedChat()
            throws Exception {

        var response = send(
                "POST",
                CHAT_PATH,
                Map.of("question", "Hello"),
                null
        );

        assertEquals(401, response.statusCode());
    }

    @Test
    void shouldRejectInvalidJwt()
            throws Exception {

        var response = send(
                "GET",
                CAPABILITIES_PATH,
                null,
                "invalid.jwt.token"
        );

        assertEquals(401, response.statusCode());
    }

    @Test
    void shouldRejectDeactivatedAccount()
            throws Exception {

        User user = createUser(Role.ADMIN);

        String accessToken = token(user);

        user.setActive(false);

        userRepository.saveAndFlush(user);

        var response = send(
                "GET",
                CAPABILITIES_PATH,
                null,
                accessToken
        );

        assertEquals(401, response.statusCode());
    }

    // =========================================
    // Authorized roles
    // =========================================

    @ParameterizedTest
    @EnumSource(Role.class)
    void shouldAllowSupportedRolesToAccessCapabilities(
            Role role
    ) throws Exception {

        User user = createUser(role);

        var response = send(
                "GET",
                CAPABILITIES_PATH,
                null,
                token(user)
        );

        assertEquals(
                200,
                response.statusCode(),
                response.body()
        );

        JsonNode data =
                json(response).get("data");

        assertEquals(
                role.name(),
                data.get("role").stringValue()
        );

        assertTrue(
                data.get("readOnly").booleanValue()
        );

        assertEquals(
                "RULE_BASED",
                data.get("mode").stringValue()
        );
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void shouldAllowAuthenticatedGreetings(
            Role role
    ) throws Exception {

        User user = createUser(role);

        var response = send(
                "POST",
                CHAT_PATH,
                Map.of("question", "Hello"),
                token(user)
        );

        assertEquals(200, response.statusCode());

        JsonNode data =
                json(response).get("data");

        assertTrue(
                data.get("success").booleanValue()
        );

        assertEquals(
                "GREETING",
                data.get("status").stringValue()
        );
    }

    // =========================================
    // Learner-only tool restrictions
    // =========================================

    @ParameterizedTest
    @EnumSource(
            value = Role.class,
            names = {"ADMIN", "TRAINER"}
    )
    void shouldRejectLearnerOnlyToolForOtherRoles(
            Role role
    ) throws Exception {

        User user = createUser(role);

        var response = send(
                "POST",
                CHAT_PATH,
                Map.of(
                        "question",
                        "Was my leave approved?"
                ),
                token(user)
        );

        assertEquals(200, response.statusCode());

        JsonNode data =
                json(response).get("data");

        assertFalse(
                data.get("success").booleanValue()
        );

        assertEquals(
                "ACCESS_DENIED",
                data.get("status").stringValue()
        );

        assertTrue(
                !data.has("data")
                        || data.get("data").isNull()
        );
    }

    // =========================================
    // Request validation
    // =========================================

    @Test
    void shouldRejectMissingQuestion()
            throws Exception {

        var response = send(
                "POST",
                CHAT_PATH,
                Map.of(),
                token(createUser(Role.ADMIN))
        );

        assertEquals(400, response.statusCode());
    }

    @Test
    void shouldRejectBlankQuestion()
            throws Exception {

        var response = send(
                "POST",
                CHAT_PATH,
                Map.of("question", "   "),
                token(createUser(Role.ADMIN))
        );

        assertEquals(400, response.statusCode());
    }

    @Test
    void shouldRejectOversizedQuestion()
            throws Exception {

        var response = send(
                "POST",
                CHAT_PATH,
                Map.of("question", "a".repeat(501)),
                token(createUser(Role.ADMIN))
        );

        assertEquals(400, response.statusCode());
    }

    @Test
    void shouldRejectOversizedPreviousTool()
            throws Exception {

        var response = send(
                "POST",
                CHAT_PATH,
                Map.of(
                        "question", "Hello",
                        "previousTool", "a".repeat(81)
                ),
                token(createUser(Role.ADMIN))
        );

        assertEquals(400, response.statusCode());
    }

    @Test
    void shouldRejectNegativeApplicationId()
            throws Exception {

        var response = send(
                "POST",
                CHAT_PATH,
                Map.of(
                        "question", "Check again",
                        "previousApplicationId", -1
                ),
                token(createUser(Role.LEARNER))
        );

        assertEquals(400, response.statusCode());
    }

    @Test
    void shouldRejectZeroApplicationId()
            throws Exception {

        var response = send(
                "POST",
                CHAT_PATH,
                Map.of(
                        "question", "Check again",
                        "previousApplicationId", 0
                ),
                token(createUser(Role.LEARNER))
        );

        assertEquals(400, response.statusCode());
    }

    // =========================================
    // Ambiguous conversation context
    // =========================================

    @Test
    void shouldRequestClarificationWithoutApplicationId()
            throws Exception {

        User user = createUser(Role.LEARNER);

        var response = send(
                "POST",
                CHAT_PATH,
                Map.of(
                        "question", "When was it approved?",
                        "previousTool",
                        "GET_MY_LEAVE_APPLICATIONS"
                ),
                token(user)
        );

        assertEquals(200, response.statusCode());

        JsonNode data =
                json(response).get("data");

        assertEquals(
                "CLARIFICATION_REQUIRED",
                data.get("status").stringValue()
        );

        assertTrue(
                data.get("message")
                        .stringValue()
                        .contains("Which leave application")
        );

        assertTrue(
                !data.has("data")
                        || data.get("data").isNull()
        );
    }
    private Long createLeaveForUser(User user) {

    return transactionTemplate.execute(status -> {

        User managedUser = entityManager.find(
                User.class,
                user.getId()
        );

        Learner learner = new Learner(
                managedUser,
                "TEST-LRN-" + user.getId(),
                "Test Institution",
                LocalDate.of(2026, 12, 1)
        );

        entityManager.persist(learner);
        entityManager.flush();

        createdLearnerIds.add(learner.getId());

        LeaveApplication application =
                new LeaveApplication(
                        learner,
                        LeaveType.FULL_DAY,
                        LocalDate.of(2026, 12, 21),
                        LocalDate.of(2026, 12, 21),
                        "Chatbot HTTP security test",
                        null
                );

        entityManager.persist(application);
        entityManager.flush();

        createdApplicationIds.add(
                application.getId()
        );

        return application.getId();
    });
}
private JsonNode requestApplication(
        User user,
        Long applicationId
) throws Exception {

    var response = send(
            "POST",
            CHAT_PATH,
            Map.of(
                    "question", "Check again",
                    "previousTool",
                    "GET_MY_LEAVE_APPLICATIONS",
                    "previousApplicationId",
                    applicationId
            ),
            token(user)
    );

    assertEquals(
            200,
            response.statusCode(),
            response.body()
    );

    return json(response).get("data");
}
// =========================================
// Own application through HTTP
// =========================================

@Test
void shouldAllowOwnApplicationContextThroughHttp()
        throws Exception {

    User user = createUser(Role.LEARNER);

    Long applicationId =
            createLeaveForUser(user);

    JsonNode data = requestApplication(
            user,
            applicationId
    );

    assertTrue(data.get("success").booleanValue());

    assertEquals(
            "SUCCESS",
            data.get("status").stringValue()
    );

    assertEquals(
            applicationId.longValue(),
            data.get("data")
                    .get("selectedApplicationId")
                    .longValue()
    );
}

// =========================================
// Cross-account application ID manipulation
// =========================================

@Test
void shouldRejectAnotherLearnersApplicationThroughHttp()
        throws Exception {

    User firstUser = createUser(Role.LEARNER);
    User secondUser = createUser(Role.LEARNER);

    createLeaveForUser(firstUser);

    Long secondApplicationId =
            createLeaveForUser(secondUser);

    JsonNode data = requestApplication(
            firstUser,
            secondApplicationId
    );

    assertFalse(
            data.get("success").booleanValue()
    );

    assertEquals(
            "ACCESS_DENIED",
            data.get("status").stringValue()
    );

    assertTrue(
            !data.has("data")
                    || data.get("data").isNull()
    );
}

// =========================================
// Nonexistent application protection
// =========================================

@Test
void shouldProtectNonexistentApplicationThroughHttp()
        throws Exception {

    User user = createUser(Role.LEARNER);

    createLeaveForUser(user);

    JsonNode data = requestApplication(
            user,
            Long.MAX_VALUE
    );

    assertFalse(
            data.get("success").booleanValue()
    );

    assertEquals(
            "ACCESS_DENIED",
            data.get("status").stringValue()
    );

    assertTrue(
            !data.has("data")
                    || data.get("data").isNull()
    );
}

// =========================================
// Application existence disclosure prevention
// =========================================

@Test
void shouldNotRevealWhetherRestrictedApplicationExists()
        throws Exception {

    User firstUser = createUser(Role.LEARNER);
    User secondUser = createUser(Role.LEARNER);

    createLeaveForUser(firstUser);

    Long secondApplicationId =
            createLeaveForUser(secondUser);

    JsonNode restricted = requestApplication(
            firstUser,
            secondApplicationId
    );

    JsonNode nonexistent = requestApplication(
            firstUser,
            Long.MAX_VALUE
    );

    assertFalse(
            restricted.get("success").booleanValue()
    );

    assertFalse(
            nonexistent.get("success").booleanValue()
    );

    assertEquals(
            "ACCESS_DENIED",
            restricted.get("status").stringValue()
    );

    assertEquals(
            restricted.get("status").stringValue(),
            nonexistent.get("status").stringValue()
    );

    assertEquals(
            restricted.get("message").stringValue(),
            nonexistent.get("message").stringValue()
    );

    assertTrue(
            !restricted.has("data")
                    || restricted.get("data").isNull()
    );

    assertTrue(
            !nonexistent.has("data")
                    || nonexistent.get("data").isNull()
    );
}

    @Test
    void learnerDocumentRosterIsPersonal() throws Exception {
        User owner = createUser(Role.LEARNER);
        Long own = createLeaveForUser(owner);
        createLeaveForUser(createUser(Role.LEARNER));
        var response = send("POST", CHAT_PATH, Map.of("question","Show my leave documents"),token(owner));
        assertEquals(200,response.statusCode(),response.body());
        var result = json(response).get("data");
        assertEquals("GET_LEAVE_ROSTER",result.get("tool").stringValue());
        var rows = result.get("data").get("records");
        assertEquals(1,rows.size());
        assertEquals(own.longValue(),rows.get(0).get("applicationId").longValue());
        assertFalse(rows.get(0).get("document").booleanValue());
    }

    @Test
    void learnerCannotRequestAcademyLeaveRoster() throws Exception {
        User user = createUser(Role.LEARNER);
        var response = send("POST",CHAT_PATH,Map.of("question","Which learners took leave this month?"),token(user));
        assertEquals(200,response.statusCode(),response.body());
        var result = json(response).get("data");
        assertEquals("ACCESS_DENIED",result.get("status").stringValue());
        assertTrue(!result.has("data") || result.get("data").isNull());
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    void isolatedRoleSmoke(Role role) throws Exception {
        var user = createUser(role);
        var token = token(user);
        var id = UUID.randomUUID().toString();
        if (role == Role.LEARNER) createLeaveForUser(user);
        if (role == Role.TRAINER) transactionTemplate.executeWithoutResult(status -> {
            var managed = entityManager.find(User.class, user.getId());
            entityManager.persist(new com.calibo.attendance.trainer.entity.Trainer(managed,
                    "TRN-" + user.getId(), "Test", LocalDate.of(2026, 1, 1)));
        });
        String expected = switch (role) {
            case ADMIN -> "GET_ACADEMY_OVERVIEW";
            case TRAINER -> "GET_ASSIGNED_LEARNERS";
            default -> "GET_LEAVE_ROSTER";
        };
        String query = switch (role) {
            case ADMIN -> "Give me an academy overview with total learner, trainer and batch counts.";
            case TRAINER -> "How many assigned learners do I have?";
            default -> "Show my leave documents. Is there a file attached to my leave request?";
        };
        for (String q : List.of(query, "Explain that again in one sentence.",
                "How many unread notifications do I have? Answer in one sentence.",
                "Explain that again in simple words in one sentence.")) {
            if (q.contains("unread")) expected = "GET_MY_NOTIFICATIONS";
            var response = send("POST", CHAT_PATH, Map.of("question", q, "conversationId", id), token);
            assertEquals(200, response.statusCode());
            var result = json(response).get("data");
            System.out.println("SYNTHETIC " + role + " " + result.get("answerSource") + " " + result.get("tool") + " " + result.get("message"));
            assertEquals("LLM",result.get("answerSource").stringValue());
            assertEquals(expected,result.get("tool").stringValue());
            String answer = result.get("message").stringValue().toLowerCase();
            assertFalse(answer.contains("could be due") || answer.contains("overlapping") || answer.contains("get_academy_overview"));
            if (expected.equals("GET_ACADEMY_OVERVIEW") || expected.equals("GET_ASSIGNED_LEARNERS"))
                assertTrue(answer.contains("learner") && !answer.contains("file"));
            if (expected.equals("GET_ACADEMY_OVERVIEW"))
                assertTrue(answer.contains("zero") || answer.contains("0") || answer.contains("no "));
            if (expected.equals("GET_LEAVE_ROSTER"))
                assertTrue(answer.contains("no ") || answer.contains("not ") || answer.contains("without"));
        }
    }
}
