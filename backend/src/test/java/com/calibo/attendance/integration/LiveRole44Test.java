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
import com.calibo.attendance.assignment.entity.*;
import com.calibo.attendance.trainer.entity.Trainer;
import com.calibo.attendance.batch.entity.Batch;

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
class LiveRole44Test {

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
                ).timeout(Duration.ofSeconds(20));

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
    private String login(User u) throws Exception {
        var csrf = send("GET","/api/auth/csrf",null,null);
        assertEquals(200,csrf.statusCode());
        String cookie = csrf.headers().allValues("set-cookie").stream()
            .filter(s -> s.startsWith("attendance_csrf=")).findFirst().orElseThrow().split(";")[0];
        var req = HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/auth/login"))
            .header("Cookie",cookie).header("X-XSRF-TOKEN",json(csrf).get("data").get("token").stringValue())
            .header("Content-Type","application/json").timeout(Duration.ofSeconds(20))
            .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(
                Map.of("identifier",u.getUsername(),"password","IntegrationTest@2026")))).build();
        var res = client.send(req,HttpResponse.BodyHandlers.ofString());
        assertEquals(200,res.statusCode(),u.getRole().name());
        var jwt=json(res).get("data").get("accessToken").stringValue();
        var cap=json(send("GET",CAPABILITIES_PATH,null,jwt)).get("data");
        assertEquals(u.getRole().name(),cap.get("role").stringValue());
        assertTrue(cap.get("readOnly").booleanValue());
        System.out.println("ROLE44 login and capabilities OK "+u.getRole());
        return jwt;
    }

    private JsonNode ask(String jwt,String question,String tool) throws Exception {
        var res=send("POST",CHAT_PATH,Map.of("question",question),jwt);
        assertEquals(200,res.statusCode());
        var reply=json(res).get("data");
        assertTrue(reply.get("success").booleanValue(),question+" "+reply);
        assertFalse(reply.get("message").stringValue().isBlank());
        if(tool!=null) assertEquals(tool,reply.get("tool").stringValue(),question+" "+reply);
        System.out.println("ROLE44 "+question+" => "+reply.get("message"));
        return reply;
    }

    private void denied(String jwt,String question) throws Exception {
        var res=send("POST",CHAT_PATH,Map.of("question",question),jwt);
        assertEquals(200,res.statusCode());
        var reply=json(res).get("data");
        assertEquals("ACCESS_DENIED",reply.get("status").stringValue(),question);
        assertFalse(reply.get("success").booleanValue());
        assertTrue(!reply.has("data") || reply.get("data").isNull());
        System.out.println("ROLE44 denied OK "+question);
    }
    @Test
    void verifyLiveRoles() throws Exception {
        User admin=createUser(Role.ADMIN), trainer=createUser(Role.TRAINER), learner=createUser(Role.LEARNER);
        Long own=createLeaveForUser(learner);
        String ad=login(admin);
        String check="Did the new batches get updated?";
        assertTrue(ask(ad,check,"GET_ACADEMY_OVERVIEW").get("message").stringValue().contains("No batches"));
        int before=ask(ad,"How many learners were there?","GET_ACADEMY_OVERVIEW").get("data").get("totalLearners").intValue();
        createLeaveForUser(createUser(Role.LEARNER));
        var now=LocalDate.now(java.time.ZoneId.of("Asia/Kolkata"));
        transactionTemplate.executeWithoutResult(tx -> {
            User manager=entityManager.find(User.class,admin.getId());
            Trainer tr=new Trainer(entityManager.find(User.class,trainer.getId()),"TR"+trainer.getId(),"Java",now.minusDays(7));
            entityManager.persist(tr);
            Batch b=new Batch("QA"+admin.getId(),"Role verification","Java",now.minusDays(5),now.plusMonths(1),new Short[]{1,2,3,4,5,6},manager);
            entityManager.persist(b);
            entityManager.persist(new TrainerBatch(tr,b,now.minusDays(3),null,manager));
            entityManager.persist(new LearnerBatch(entityManager.find(Learner.class,createdLearnerIds.get(0)),b,now.minusDays(3),null,manager));
        });
        assertEquals(before+1,ask(ad,"How many learners were there?","GET_ACADEMY_OVERVIEW").get("data").get("totalLearners").intValue());
        assertEquals(1,ask(ad,"How many batches were there in total?","GET_ACADEMY_OVERVIEW").get("data").get("totalBatches").intValue());
        var saved=ask(ad,check,"GET_ACADEMY_OVERVIEW").get("message").stringValue();
        assertTrue(saved.contains("Role verification") && saved.contains("created"),saved);
        assertEquals(1,jdbcTemplate.update("UPDATE batches SET batch_name = ?, updated_at = CURRENT_TIMESTAMP WHERE batch_code = ?", "Edited role verification","QA"+admin.getId()));
        var edited=ask(ad,check,"GET_ACADEMY_OVERVIEW").get("message").stringValue();
        assertTrue(edited.contains("Edited role verification") && edited.contains("last updated"),edited);
        denied(ad,"Was my leave approved?");
        String tr=login(trainer);
        var roster=ask(tr,"Show my assigned learners","GET_ASSIGNED_LEARNERS").get("data").get("records");
        assertEquals(1,roster.size());
        assertEquals("TEST-LRN-"+learner.getId(),roster.get(0).get("code").stringValue());
        denied(tr,check);
        denied(tr,"Was my leave approved?");
        String lr=login(learner);
        var personal=ask(lr,"Show my leave documents","GET_LEAVE_ROSTER").get("data").get("records");
        assertEquals(1,personal.size());
        assertEquals(own.longValue(),personal.get(0).get("applicationId").longValue());
        denied(lr,check);
        denied(lr,"Which learners took leave this month?");
        var combined=ask(lr,"Show my attendance today, leave summary and upcoming holidays",null);
        assertEquals("SUCCESS",combined.get("status").stringValue());
        assertTrue(combined.get("message").stringValue().split("\\n\\n").length>=3);
        System.out.println("ROLE44 ALL THREE PASSED");
    }
}
