package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.chatbot.tools.ChatbotToolName;
import com.calibo.attendance.chatbot.tools.ChatbotToolRegistry;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChatbotConversationContextServiceTest {

    private ChatbotToolRegistry toolRegistry;

    private ChatbotConversationContextService service;

    private static final String LEAVE_TOOL =
            ChatbotToolName.GET_MY_LEAVE_APPLICATIONS
                    .name();

    private static final Long APPLICATION_ID = 25L;

    @BeforeEach
    void setUp() {

        toolRegistry = mock(ChatbotToolRegistry.class);

        when(toolRegistry.isAllowed(
                any(ChatbotToolName.class)
        )).thenReturn(true);

        service = new ChatbotConversationContextService(
                toolRegistry
        );
    }

    // =========================================
    // Record-specific follow-up questions
    // =========================================

    @ParameterizedTest
    @ValueSource(strings = {
        "When was it approved?",
        "When was it rejected?",
        "Was it half day?",
        "How many days?",
        "Who approved it?",
        "What date?",
        "Why was it rejected?",
        "Check again",
        "Show details",
        "Tell me more"
    })
    void shouldPreserveApplicationReference(
            String question
    ) {

        var result = service.resolveContext(
                question,
                LEAVE_TOOL,
                APPLICATION_ID
        );

        assertAll(
                () -> assertEquals(
                        APPLICATION_ID,
                        result.applicationId()
                ),

                () -> assertEquals(
                        question,
                        result.question()
                ),

                () -> assertFalse(
                        result.clarificationRequired()
                )
        );
    }

    // =========================================
    // Missing application reference
    // =========================================

    @Test
    void shouldRequestClarificationWithoutReference() {

        var result = service.resolveContext(
                "When was it approved?",
                LEAVE_TOOL,
                null
        );

        assertTrue(
                result.clarificationRequired()
        );

        assertNull(result.applicationId());
    }

    // =========================================
    // Invalid application references
    // =========================================

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L})
    void shouldRejectInvalidApplicationReference(
            long applicationId
    ) {

        var result = service.resolveContext(
                "When was it approved?",
                LEAVE_TOOL,
                applicationId
        );

        assertTrue(
                result.clarificationRequired()
        );

        assertNull(result.applicationId());
    }

    // =========================================
    // New date overrides previous application
    // =========================================

    @ParameterizedTest
    @ValueSource(strings = {
        "What about 15 December 2026?",
        "What about tomorrow?",
        "What about 20/12/2026?"
    })
    void shouldStartNewDateSearch(String question) {

        var result = service.resolveContext(
                question,
                LEAVE_TOOL,
                APPLICATION_ID
        );

        assertNull(result.applicationId());

        assertFalse(
                result.clarificationRequired()
        );

        assertEquals(
                "Check my leave application. " + question,
                result.question()
        );
    }

    // =========================================
    // Independent questions
    // =========================================

    @ParameterizedTest
    @ValueSource(strings = {
        "What is my attendance percentage?",
        "Show my leave balance",
        "Show my dashboard",
        "How do I apply for leave?"
    })
    void shouldNotReuseUnrelatedContext(
            String question
    ) {

        var result = service.resolveContext(
                question,
                LEAVE_TOOL,
                APPLICATION_ID
        );

        assertEquals(
                question,
                result.question()
        );

        assertNull(result.applicationId());

        assertFalse(
                result.clarificationRequired()
        );
    }

    // =========================================
    // Unauthorized context tool
    // =========================================

    @Test
    void shouldRejectUnauthorizedContextTool() {

        when(toolRegistry.isAllowed(
                ChatbotToolName.GET_MY_LEAVE_APPLICATIONS
        )).thenReturn(false);

        var result = service.resolveContext(
                "When was it approved?",
                LEAVE_TOOL,
                APPLICATION_ID
        );

        assertNull(result.applicationId());

        assertEquals(
                "When was it approved?",
                result.question()
        );

        assertFalse(
                result.clarificationRequired()
        );
    }

    // =========================================
    // Missing or unknown previous tool
    // =========================================

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"UNKNOWN_TOOL"})
    void shouldIgnoreInvalidPreviousTool(
            String previousTool
    ) {

        var result = service.resolveContext(
                "When was it approved?",
                previousTool,
                APPLICATION_ID
        );

        assertNull(result.applicationId());

        assertEquals(
                "When was it approved?",
                result.question()
        );
    }

    // =========================================
    // History requests must clear selection
    // =========================================

    @Test
    void shouldClearReferenceForHistoryRequest() {

        var result = service.resolveContext(
                "Show all",
                LEAVE_TOOL,
                APPLICATION_ID
        );

        assertNull(result.applicationId());

        assertFalse(
                result.clarificationRequired()
        );

        assertEquals(
                "Show my leave application history.",
                result.question()
        );
    }
}