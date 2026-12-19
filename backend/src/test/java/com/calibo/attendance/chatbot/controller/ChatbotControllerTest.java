package com.calibo.attendance.chatbot.controller;

import com.calibo.attendance.chatbot.dto.ChatbotRequest;
import com.calibo.attendance.chatbot.service.ChatbotOrchestrationService;
import com.calibo.attendance.chatbot.service.ChatbotConversationContextService;
import com.calibo.attendance.chatbot.service.ChatbotConversationContextService.ResolvedContext;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;

import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.ForbiddenException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.http.HttpStatus;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChatbotControllerTest {

    private ChatbotOrchestrationService
            orchestrationService;

    private AuthorizationService
            authorizationService;

    private ChatbotConversationContextService
            conversationContextService;

    private ChatbotController controller;

    @BeforeEach
    void setUp() {

        orchestrationService =
                mock(ChatbotOrchestrationService.class);

        authorizationService =
                mock(AuthorizationService.class);

        conversationContextService =
                mock(ChatbotConversationContextService.class);

        controller = new ChatbotController(
                orchestrationService,
                authorizationService,
                conversationContextService
        );
    }

    private Map<String, Object> result(
            boolean success,
            String status,
            String message,
            String tool,
            Object data
    ) {

        Map<String, Object> response =
                new LinkedHashMap<>();

        response.put("success", success);
        response.put("status", status);
        response.put("message", message);
        response.put("tool", tool);
        response.put("data", data);
        response.put("generatedAt", Instant.now());

        return response;
    }

    // =========================================
    // Normal chatbot request
    // =========================================

    @Test
    void shouldProcessNormalQuestion() {

        ChatbotRequest request =
                new ChatbotRequest("Hello");

        when(conversationContextService.resolveContext(
                "Hello",
                null,
                null
        )).thenReturn(
                new ResolvedContext(
                        "Hello",
                        null,
                        false
                )
        );

        when(orchestrationService.processQuestion(
                "Hello",
                null
        )).thenReturn(
                result(
                        true,
                        "GREETING",
                        "Hello! How can I help you?",
                        null,
                        null
                )
        );

        var response = controller.chat(request);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertNotNull(response.getBody());

        assertTrue(response.getBody().success());

        assertEquals(
                "GREETING",
                response.getBody().data().status()
        );

        verify(orchestrationService)
                .processQuestion("Hello", null);
    }

    // =========================================
    // Exact application context
    // =========================================

    @Test
    void shouldPassResolvedApplicationIdToOrchestration() {

        ChatbotRequest request =
                new ChatbotRequest(
                        "When was it approved?",
                        "GET_MY_LEAVE_APPLICATIONS",
                        25L
                );

        when(conversationContextService.resolveContext(
                request.question(),
                request.previousTool(),
                request.previousApplicationId()
        )).thenReturn(
                new ResolvedContext(
                        request.question(),
                        25L,
                        false
                )
        );

        when(orchestrationService.processQuestion(
                request.question(),
                25L
        )).thenReturn(
                result(
                        true,
                        "SUCCESS",
                        "Your leave was approved.",
                        "GET_MY_LEAVE_APPLICATIONS",
                        Map.of("selectedApplicationId", 25L)
                )
        );

        var response = controller.chat(request);

        assertEquals(
                "SUCCESS",
                response.getBody().data().status()
        );

        verify(orchestrationService)
                .processQuestion(
                        request.question(),
                        25L
                );
    }

    // =========================================
    // Missing application context
    // =========================================

    @Test
    void shouldReturnClarificationWithoutRetrievingData() {

        ChatbotRequest request =
                new ChatbotRequest(
                        "When was it approved?",
                        "GET_MY_LEAVE_APPLICATIONS"
                );

        when(conversationContextService.resolveContext(
                request.question(),
                request.previousTool(),
                null
        )).thenReturn(
                new ResolvedContext(
                        request.question(),
                        null,
                        true
                )
        );

        var response = controller.chat(request);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        var chatbotResponse =
                response.getBody().data();

        assertTrue(chatbotResponse.success());

        assertEquals(
                "CLARIFICATION_REQUIRED",
                chatbotResponse.status()
        );

        assertNull(chatbotResponse.data());
        assertNull(chatbotResponse.tool());

        assertTrue(
                chatbotResponse.message()
                        .contains("Which leave application")
        );

        verifyNoInteractions(orchestrationService);
    }

    // =========================================
    // Expanded question length
    // =========================================

    @Test
    void shouldRejectOversizedResolvedQuestion() {

        ChatbotRequest request =
                new ChatbotRequest("Check again");

        when(conversationContextService.resolveContext(
                "Check again",
                null,
                null
        )).thenReturn(
                new ResolvedContext(
                        "a".repeat(501),
                        null,
                        false
                )
        );

        var response = controller.chat(request);

        assertEquals(
                "CLARIFICATION_REQUIRED",
                response.getBody().data().status()
        );

        verifyNoInteractions(orchestrationService);
    }

    // =========================================
    // Role authorization
    // =========================================

    @Test
    void shouldCheckAuthorizationBeforeProcessing() {

        doThrow(
                new ForbiddenException("Access denied")
        ).when(authorizationService)
                .requireAnyRole(
                        Role.ADMIN,
                        Role.TRAINER,
                        Role.LEARNER
                );

        assertThrows(
                ForbiddenException.class,
                () -> controller.chat(
                        new ChatbotRequest("Hello")
                )
        );

        verifyNoInteractions(
                conversationContextService,
                orchestrationService
        );
    }

    // =========================================
    // Permission authorization
    // =========================================

    @Test
    void shouldRejectMissingChatbotPermission() {

        doThrow(
                new ForbiddenException("Permission denied")
        ).when(authorizationService)
                .requirePermission(
                        Permission.CHATBOT_ACCESS
                );

        assertThrows(
                ForbiddenException.class,
                () -> controller.chat(
                        new ChatbotRequest("Hello")
                )
        );

        verifyNoInteractions(
                conversationContextService,
                orchestrationService
        );
    }

    // =========================================
    // Capabilities
    // =========================================

    @Test
    void shouldReturnAuthorizedCapabilities() {

        Map<String, Object> capabilities = Map.of(
                "role", "LEARNER",
                "readOnly", true,
                "mode", "RULE_BASED",
                "availableTools", List.of()
        );

        when(orchestrationService.getCapabilities())
                .thenReturn(capabilities);

        var response =
                controller.getCapabilities();

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertEquals(
                capabilities,
                response.getBody().data()
        );

        var order = inOrder(
                authorizationService,
                orchestrationService
        );

        order.verify(authorizationService)
                .requireAnyRole(
                        Role.ADMIN,
                        Role.TRAINER,
                        Role.LEARNER
                );

        order.verify(authorizationService)
                .requirePermission(
                        Permission.CHATBOT_ACCESS
                );

        order.verify(orchestrationService)
                .getCapabilities();
    }

    @Test
    void shouldProtectCapabilitiesWithPermission() {

        doThrow(
                new ForbiddenException("Permission denied")
        ).when(authorizationService)
                .requirePermission(
                        Permission.CHATBOT_ACCESS
                );

        assertThrows(
                ForbiddenException.class,
                controller::getCapabilities
        );

        verifyNoInteractions(orchestrationService);
    }

    // =========================================
    // Business-level error response
    // =========================================

    @Test
    void shouldPreserveAccessDeniedResponse() {

        ChatbotRequest request =
                new ChatbotRequest(
                        "Was my leave approved?"
                );

        when(conversationContextService.resolveContext(
                request.question(),
                null,
                null
        )).thenReturn(
                new ResolvedContext(
                        request.question(),
                        null,
                        false
                )
        );

        when(orchestrationService.processQuestion(
                request.question(),
                null
        )).thenReturn(
                result(
                        false,
                        "ACCESS_DENIED",
                        "You cannot access this information.",
                        "GET_MY_LEAVE_APPLICATIONS",
                        null
                )
        );

        var response = controller.chat(request);

        assertEquals(
                HttpStatus.OK,
                response.getStatusCode()
        );

        assertFalse(
                response.getBody().data().success()
        );

        assertEquals(
                "ACCESS_DENIED",
                response.getBody().data().status()
        );

        assertNull(
                response.getBody().data().data()
        );
    }

    // =========================================
    // DTO validation
    // =========================================

    @Test
    void shouldAcceptValidRequest() {

        try (ValidatorFactory factory =
                     Validation.buildDefaultValidatorFactory()) {

            var violations = factory.getValidator()
                    .validate(
                            new ChatbotRequest(
                                    "Check my leave status",
                                    "GET_MY_LEAVE_APPLICATIONS",
                                    25L
                            )
                    );

            assertTrue(violations.isEmpty());
        }
    }

    @Test
    void shouldRejectNullQuestion() {

        try (ValidatorFactory factory =
                     Validation.buildDefaultValidatorFactory()) {

            var violations = factory.getValidator()
                    .validate(new ChatbotRequest(null));

            assertFalse(violations.isEmpty());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "   "})
    void shouldRejectBlankQuestion(String question) {

        try (ValidatorFactory factory =
                     Validation.buildDefaultValidatorFactory()) {

            var violations = factory.getValidator()
                    .validate(new ChatbotRequest(question));

            assertFalse(violations.isEmpty());
        }
    }

    @Test
    void shouldRejectQuestionExceedingMaximumLength() {

        try (ValidatorFactory factory =
                     Validation.buildDefaultValidatorFactory()) {

            var violations = factory.getValidator()
                    .validate(
                            new ChatbotRequest(
                                    "a".repeat(501)
                            )
                    );

            assertFalse(violations.isEmpty());
        }
    }

    @Test
    void shouldRejectOversizedPreviousTool() {

        try (ValidatorFactory factory =
                     Validation.buildDefaultValidatorFactory()) {

            var violations = factory.getValidator()
                    .validate(
                            new ChatbotRequest(
                                    "Hello",
                                    "a".repeat(81)
                            )
                    );

            assertFalse(violations.isEmpty());
        }
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L, -100L})
    void shouldRejectInvalidApplicationId(long id) {

        try (ValidatorFactory factory =
                     Validation.buildDefaultValidatorFactory()) {

            var violations = factory.getValidator()
                    .validate(
                            new ChatbotRequest(
                                    "Check again",
                                    "GET_MY_LEAVE_APPLICATIONS",
                                    id
                            )
                    );

            assertFalse(violations.isEmpty());
        }
    }

    @Test
    void shouldAcceptOptionalConversationContext() {

        try (ValidatorFactory factory =
                     Validation.buildDefaultValidatorFactory()) {

            var violations = factory.getValidator()
                    .validate(
                            new ChatbotRequest("Hello")
                    );

            assertTrue(violations.isEmpty());
        }
    }
}