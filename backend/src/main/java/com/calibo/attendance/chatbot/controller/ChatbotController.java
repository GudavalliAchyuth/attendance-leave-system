package com.calibo.attendance.chatbot.controller;

import com.calibo.attendance.chatbot.dto.ChatbotRequest;
import com.calibo.attendance.chatbot.dto.ChatbotResponse;

import com.calibo.attendance.chatbot.service.ChatbotOrchestrationService;
import com.calibo.attendance.chatbot.service.ChatbotConversationContextService;

import com.calibo.attendance.auth.authorization.model.Permission;
import com.calibo.attendance.auth.authorization.service.AuthorizationService;

import com.calibo.attendance.common.dto.ApiResponse;
import com.calibo.attendance.common.enums.Role;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/chatbot")
public class ChatbotController {

    private final ChatbotOrchestrationService
            orchestrationService;

    private final AuthorizationService
            authorizationService;

    private final ChatbotConversationContextService
            conversationContextService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.calibo.attendance.chatbot.service.GroundedChatService groundedChat;

    public ChatbotController(
            ChatbotOrchestrationService orchestrationService,
            AuthorizationService authorizationService,
            ChatbotConversationContextService conversationContextService
    ) {

        this.orchestrationService =
                orchestrationService;

        this.authorizationService =
                authorizationService;

        this.conversationContextService =
                conversationContextService;
    }

    // =========================================
    // Submit chatbot question
    // =========================================

    @PostMapping("/chat")
    public ResponseEntity<ApiResponse<ChatbotResponse>> chat(

            @Valid
            @RequestBody
            ChatbotRequest request

    ) {

        requireChatbotAccess();

        var context =
                conversationContextService.resolveContext(
                        request.question(),
                        request.previousTool(),
                        request.previousApplicationId()
                );

        // Clarification without business data retrieval.

        if (context.clarificationRequired()) {

            return clarificationResponse(
                    "Which leave application do you mean? "
                    + "Please specify the leave date or say "
                    + "'my latest leave application'."
            );
        }

        String resolvedQuestion =
                context.question();

        // Preserve question length validation.

        if (resolvedQuestion != null
                && resolvedQuestion.length() > 500) {

            return clarificationResponse(
                    "Please shorten your question "
                    + "and include the relevant leave date."
            );
        }

        if (groundedChat != null) {
            var answer = groundedChat.answer(request, context);
            if (answer.isPresent()) {
                return ResponseEntity.ok(ApiResponse.success(
                        "Chatbot request processed successfully.", answer.get()));
            }
        }

        // Record-specific or normal orchestration.

        var result =
                orchestrationService.processQuestion(
                        resolvedQuestion,
                        context.applicationId()
                );

        ChatbotResponse response =
                ChatbotResponse.from(result);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Chatbot request processed successfully.",
                        response
                )
        );
    }

    // =========================================
    // Retrieve chatbot capabilities
    // =========================================

    @GetMapping("/capabilities")
    public ResponseEntity<ApiResponse<Map<String, Object>>>
            getCapabilities() {

        requireChatbotAccess();

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Chatbot capabilities retrieved successfully.",
                        orchestrationService.getCapabilities()
                )
        );
    }

    // =========================================
    // Clarification response
    // =========================================

    private ResponseEntity<ApiResponse<ChatbotResponse>>
            clarificationResponse(String message) {

        ChatbotResponse response =
                new ChatbotResponse(
                        true,
                        "CLARIFICATION_REQUIRED",
                        message,
                        null,
                        null,
                        Instant.now()
                );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Chatbot clarification required.",
                        response
                )
        );
    }

    // =========================================
    // Chatbot access control
    // =========================================

    private void requireChatbotAccess() {

        authorizationService.requireAnyRole(
                Role.ADMIN,
                Role.TRAINER,
                Role.LEARNER
        );

        authorizationService.requirePermission(
                Permission.CHATBOT_ACCESS
        );
    }
}