package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.chatbot.tools.ChatbotToolName;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ChatbotIntentServiceTest {

    private ChatbotIntentService service;

    @ParameterizedTest
    @ValueSource(strings = {"Did the new batches get updated?", "Have the latest batches been saved?",
            "Was the new batch added?"})
    void batchStatusUsesLiveRecords(String question) {
        var selection = service.identifyIntent(question);
        assertEquals(ChatbotToolName.GET_ACADEMY_OVERVIEW, selection.toolName());
        assertEquals("recentBatches", selection.arguments().get("view"));
    }

    @Test
    void countsAndEditInstructionsAreNotBatchStatusQuestions() {
        assertTrue(service.identifyIntent("How many batches are there?").arguments().isEmpty());
        assertFalse(service.identifyIntent("Update the new batches").arguments().containsKey("view"));
    }

    @BeforeEach
    void setUp() {

        service = new ChatbotIntentService();
    }

    // =========================================
    // Tool selection
    // =========================================

    @ParameterizedTest
    @CsvSource({
        "Did my leave get approved?, GET_MY_LEAVE_APPLICATIONS",
        "Was my leave rejected?, GET_MY_LEAVE_APPLICATIONS",
        "Show my leave application history, GET_MY_LEAVE_APPLICATIONS",
        "Show my approved leave applications, GET_MY_LEAVE_APPLICATIONS",
        "Show my pending leave applications, GET_MY_LEAVE_APPLICATIONS",
        "Do I have leave tomorrow?, GET_MY_LEAVE_APPLICATIONS",
        "Was my leave on 15 December approved?, GET_MY_LEAVE_APPLICATIONS",
        "Show my leave balance, GET_MY_LEAVE_BALANCE",
        "How many pending leave applications are there?, GET_PENDING_LEAVE_APPLICATIONS",
        "What is my attendance percentage?, GET_MY_ATTENDANCE_SUMMARY",
        "Show my attendance today, GET_TODAY_ATTENDANCE",
        "How many assigned learners do I have?, GET_ASSIGNED_LEARNERS",
        "How many learners are assigned to me?, GET_ASSIGNED_LEARNERS",
        "Show my assigned batches, GET_MY_BATCHES",
        "How many unread notifications do I have?, GET_MY_NOTIFICATIONS",
        "Show my dashboard, GET_MY_DASHBOARD",
        "Show academy statistics, GET_ACADEMY_OVERVIEW",
        "Show unassigned learners, GET_UNASSIGNED_LEARNERS",
        "Show unassigned trainers, GET_UNASSIGNED_TRAINERS",
        "How do I apply for leave?, SEARCH_PLATFORM_KNOWLEDGE",
        "What are the available modules?, GET_AVAILABLE_MODULES"
    })
    void shouldSelectCorrectTool(
            String question,
            ChatbotToolName expectedTool
    ) {

        var result = service.identifyIntent(question);

        assertEquals(
                expectedTool,
                result.toolName()
        );
    }

    // =========================================
    // Preserve original leave question
    // =========================================

    @Test
    void shouldPreserveOriginalLeaveQuestion() {

        String question =
                "  Was my leave on 15/12/2026 approved?  ";

        var result = service.identifyIntent(question);

        assertEquals(
                ChatbotToolName.GET_MY_LEAVE_APPLICATIONS,
                result.toolName()
        );

        assertEquals(
                question.trim(),
                result.arguments().get("question")
        );
    }

    // =========================================
    // Invalid questions
    // =========================================

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void shouldRejectEmptyQuestions(String question) {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.identifyIntent(question)
        );
    }

    @Test
    void shouldRejectQuestionsExceedingLimit() {

        String question = "a".repeat(501);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.identifyIntent(question)
        );
    }
}