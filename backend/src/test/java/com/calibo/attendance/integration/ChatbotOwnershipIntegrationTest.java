package com.calibo.attendance.integration;

import com.calibo.attendance.auth.security.CustomUserDetails;
import com.calibo.attendance.auth.service.JwtService;
import com.calibo.attendance.auth.security.CustomJwtAuthenticationConverter;

import com.calibo.attendance.chatbot.service.ChatbotLiveDataService;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.enums.LeaveType;
import com.calibo.attendance.common.exception.ForbiddenException;
import com.calibo.attendance.learner.entity.Learner;
import com.calibo.attendance.leave.entity.LeaveApplication;
import com.calibo.attendance.user.entity.User;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK
)
@ActiveProfiles("test")
@Transactional
class ChatbotOwnershipIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private ChatbotLiveDataService liveDataService;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private CustomJwtAuthenticationConverter jwtConverter;

    private User firstUser;
    private User secondUser;

    private Long firstApplicationId;
    private Long secondApplicationId;

    private static final LocalDate LEAVE_DATE =
            LocalDate.of(2026, 12, 21);

    @BeforeEach
    void setUp() {

        SecurityContextHolder.clearContext();

        String databaseName = (String) entityManager
                .createNativeQuery(
                        "SELECT current_database()"
                )
                .getSingleResult();

        assertEquals(
                "attendance_test_db",
                databaseName
        );

        firstUser = createUser(Role.LEARNER);
        secondUser = createUser(Role.LEARNER);

        Learner firstLearner =
                createLearner(firstUser);

        Learner secondLearner =
                createLearner(secondUser);

        firstApplicationId =
                createLeave(firstLearner).getId();

        secondApplicationId =
                createLeave(secondLearner).getId();

        entityManager.flush();
    }

    @AfterEach
    void clearAuthentication() {

        SecurityContextHolder.clearContext();
    }

    private <T> T persist(T entity) {

        entityManager.persist(entity);
        entityManager.flush();

        return entity;
    }

    private User createUser(Role role) {

        String suffix = UUID.randomUUID()
                .toString()
                .replace("-", "");

        return persist(new User(
                "test_" + suffix,
                suffix + "@example.test",
                "TEST_ONLY_NOT_A_REAL_PASSWORD_HASH",
                "Chatbot Integration User",
                null,
                role
        ));
    }

    private Learner createLearner(User user) {

        return persist(new Learner(
                user,
                "TEST-LRN-" + user.getId(),
                "Test Institution",
                LocalDate.of(2026, 12, 1)
        ));
    }

    private LeaveApplication createLeave(
            Learner learner
    ) {

        return persist(new LeaveApplication(
                learner,
                LeaveType.FULL_DAY,
                LEAVE_DATE,
                LEAVE_DATE,
                "Chatbot integration test leave",
                null
        ));
    }

    private void authenticate(User user) {

        String token =
                jwtService.generateAccessToken(
                        new CustomUserDetails(user)
                );

        var jwt = jwtDecoder.decode(token);

        var authentication =
                jwtConverter.convert(jwt);

        assertNotNull(authentication);

        var context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);

        SecurityContextHolder.setContext(context);
    }

    // =========================================
    // Own application access
    // =========================================

    @Test
    void shouldAllowLearnerToReadOwnApplication() {

        authenticate(firstUser);

        var result =
                liveDataService.getMyLeaveApplicationById(
                        firstApplicationId
                );

        assertEquals(
                firstApplicationId,
                result.get("selectedApplicationId")
        );

        Map<?, ?> application = assertInstanceOf(
                Map.class,
                result.get("latestApplication")
        );

        assertEquals(
                firstApplicationId,
                application.get("applicationId")
        );
    }

    // =========================================
    // Cross-account access prevention
    // =========================================

    @Test
    void shouldRejectAnotherLearnersApplication() {

        authenticate(firstUser);

        assertThrows(
                ForbiddenException.class,
                () -> liveDataService
                        .getMyLeaveApplicationById(
                                secondApplicationId
                        )
        );
    }

    @Test
    void shouldEnforceOwnershipInBothDirections() {

        authenticate(secondUser);

        assertThrows(
                ForbiddenException.class,
                () -> liveDataService
                        .getMyLeaveApplicationById(
                                firstApplicationId
                        )
        );
    }

    // =========================================
    // Personal leave history isolation
    // =========================================

    @Test
    void shouldReturnOnlyAuthenticatedLearnersHistory() {

        authenticate(firstUser);

        var result =
                liveDataService.getMyLeaveApplications();

        List<?> applications = assertInstanceOf(
                List.class,
                result.get("applications")
        );

        assertEquals(1, applications.size());

        Map<?, ?> application = assertInstanceOf(
                Map.class,
                applications.getFirst()
        );

        assertEquals(
                firstApplicationId,
                application.get("applicationId")
        );

        assertNotEquals(
                secondApplicationId,
                application.get("applicationId")
        );
    }

    // =========================================
    // Filtered search ownership isolation
    // =========================================

    @Test
    void shouldReturnOnlyOwnDateSpecificApplications() {

        authenticate(firstUser);

        var result =
                liveDataService.getMyLeaveApplications(
                        "Show my leave on 21 December 2026"
                );

        assertEquals(
                true,
                result.get("dateFilterApplied")
        );

        List<?> applications = assertInstanceOf(
                List.class,
                result.get("applications")
        );

        assertEquals(1, applications.size());

        Map<?, ?> application = assertInstanceOf(
                Map.class,
                applications.getFirst()
        );

        assertEquals(
                firstApplicationId,
                application.get("applicationId")
        );
    }

    // =========================================
    // Account switching
    // =========================================

    @Test
    void shouldRespectAccountSwitching() {

        authenticate(firstUser);

        var firstResult =
                liveDataService.getMyLeaveApplicationById(
                        firstApplicationId
                );

        assertEquals(
                firstApplicationId,
                firstResult.get("selectedApplicationId")
        );

        authenticate(secondUser);

        var secondResult =
                liveDataService.getMyLeaveApplicationById(
                        secondApplicationId
                );

        assertEquals(
                secondApplicationId,
                secondResult.get("selectedApplicationId")
        );

        assertThrows(
                ForbiddenException.class,
                () -> liveDataService
                        .getMyLeaveApplicationById(
                                firstApplicationId
                        )
        );
    }

    // =========================================
    // Unauthorized roles
    // =========================================

    @Test
    void shouldRejectAdminFromLearnerOnlyTool() {

        authenticate(createUser(Role.ADMIN));

        assertThrows(
                ForbiddenException.class,
                () -> liveDataService
                        .getMyLeaveApplicationById(
                                firstApplicationId
                        )
        );
    }

    @Test
    void shouldRejectTrainerFromLearnerOnlyTool() {

        authenticate(createUser(Role.TRAINER));

        assertThrows(
                ForbiddenException.class,
                () -> liveDataService
                        .getMyLeaveApplicationById(
                                firstApplicationId
                        )
        );
    }
}