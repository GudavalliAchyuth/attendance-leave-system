package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.chatbot.tools.ChatbotToolName;
import com.calibo.attendance.chatbot.tools.ChatbotToolRegistry;
import com.calibo.attendance.chatbot.tools.ChatbotToolExecutor;
import com.calibo.attendance.common.enums.Role;
import com.calibo.attendance.common.exception.ForbiddenException;
import com.calibo.attendance.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChatbotOrchestrationServiceTest {

    private ChatbotIntentService intentService;
    private ChatbotPromptService promptService;
    private ChatbotAccountContextService accountContextService;
    private ChatbotToolRegistry toolRegistry;
    private ChatbotToolExecutor toolExecutor;
    private ChatbotLeaveResponseService leaveResponseService;
    private ChatbotLiveDataService liveDataService;

    private ChatbotOrchestrationService service;

    @BeforeEach
    void setUp() {

        intentService = new ChatbotIntentService();

        promptService =
                mock(ChatbotPromptService.class);

        accountContextService =
                mock(ChatbotAccountContextService.class);

        toolRegistry =
                mock(ChatbotToolRegistry.class);

        toolExecutor =
                mock(ChatbotToolExecutor.class);

        leaveResponseService =
                mock(ChatbotLeaveResponseService.class);

        liveDataService =
                mock(ChatbotLiveDataService.class);

        when(accountContextService.getCurrentRole())
                .thenReturn(Role.LEARNER);

        when(toolRegistry.isAllowed(
                any(ChatbotToolName.class)
        )).thenReturn(true);

        service = new ChatbotOrchestrationService(
                intentService,
                promptService,
                accountContextService,
                toolRegistry,
                toolExecutor,
                leaveResponseService,
                liveDataService
        );
    }

    // =========================================
    // Greeting
    // =========================================

    @ParameterizedTest
    @ValueSource(strings = {
        "Hi", "Hello!", "Good morning"
    })
    void shouldRespondToGreetings(String question) {

        var result = service.processQuestion(question);

        assertEquals(true, result.get("success"));
        assertEquals("GREETING", result.get("status"));

        assertNull(result.get("tool"));
        assertNull(result.get("data"));

        verifyNoInteractions(
                toolExecutor,
                liveDataService
        );
    }

    @Test
    void shouldRespondToThankYou() {

        var result =
                service.processQuestion("Thank you!");

        assertEquals(true, result.get("success"));
        assertEquals("SUCCESS", result.get("status"));

        assertTrue(
                result.get("message")
                        .toString()
                        .contains("welcome")
        );

        verifyNoInteractions(toolExecutor);
    }

    // =========================================
    // Normal attendance request
    // =========================================

    @Test
    void shouldGenerateAttendanceResponse() {

        when(toolExecutor.execute(
                eq(ChatbotToolName.GET_MY_ATTENDANCE_SUMMARY),
                anyMap()
        )).thenReturn(
                Map.of(
                        "available", true,
                        "attendancePercentage", 92.5,
                        "presentDays", 37,
                        "workingDays", 40
                )
        );

        var result = service.processQuestion(
                "What is my attendance percentage?"
        );

        assertEquals(true, result.get("success"));
        assertEquals("SUCCESS", result.get("status"));

        assertTrue(
                result.get("message")
                        .toString()
                        .contains("92.5%")
        );

        assertEquals(
                "GET_MY_ATTENDANCE_SUMMARY",
                result.get("tool")
        );
    }

    // =========================================
    // Personal leave request
    // =========================================

    @Test
    void shouldUseLeaveResponseFormatter() {

        String question = "Was my leave approved?";

        Map<String, Object> data = Map.of(
                "totalApplications", 1L
        );

        when(toolExecutor.execute(
                eq(ChatbotToolName.GET_MY_LEAVE_APPLICATIONS),
                anyMap()
        )).thenReturn(data);

        when(leaveResponseService.buildMessage(
                question, data
        )).thenReturn(
                "Your leave has been approved."
        );

        var result = service.processQuestion(question);

        assertEquals(true, result.get("success"));

        assertEquals(
                "Your leave has been approved.",
                result.get("message")
        );

        verify(leaveResponseService)
                .buildMessage(question, data);
    }

    // =========================================
    // Record-specific follow-up
    // =========================================

    @Test
    void shouldRetrieveExactReferencedApplication() {

        Map<String, Object> data = Map.of(
                "recordSpecific", true,
                "selectedApplicationId", 25L
        );

        when(liveDataService
                .getMyLeaveApplicationById(25L))
                .thenReturn(data);

        when(leaveResponseService.buildMessage(
                "When was my leave reviewed?",
                data
        )).thenReturn(
                "Your leave was approved on 14 December."
        );

        var result = service.processQuestion(
                "When was it approved?",
                25L
        );

        assertEquals(true, result.get("success"));
        assertEquals("SUCCESS", result.get("status"));

        assertEquals(data, result.get("data"));

        assertEquals(
                "GET_MY_LEAVE_APPLICATIONS",
                result.get("tool")
        );

        verify(liveDataService)
                .getMyLeaveApplicationById(25L);

        verifyNoInteractions(toolExecutor);
    }

    // =========================================
    // Follow-up question normalization
    // =========================================

    @Test
    void shouldNormalizeDurationFollowUp() {

        Map<String, Object> data = Map.of(
                "recordSpecific", true,
                "selectedApplicationId", 25L
        );

        when(liveDataService
                .getMyLeaveApplicationById(25L))
                .thenReturn(data);

        when(leaveResponseService.buildMessage(
                "What is the leave type and duration?",
                data
        )).thenReturn(
                "Your leave duration is one day."
        );

        var result = service.processQuestion(
                "How many days?",
                25L
        );

        assertEquals(true, result.get("success"));

        verify(leaveResponseService)
                .buildMessage(
                        "What is the leave type and duration?",
                        data
                );
    }

    // =========================================
    // Unauthorized normal request
    // =========================================

    @Test
    void shouldRejectUnauthorizedTool() {

        when(toolRegistry.isAllowed(
                ChatbotToolName.GET_ACADEMY_OVERVIEW
        )).thenReturn(false);

        var result = service.processQuestion(
                "Show academy statistics"
        );

        assertEquals(false, result.get("success"));
        assertEquals("ACCESS_DENIED", result.get("status"));

        assertNull(result.get("data"));

        verifyNoInteractions(toolExecutor);
    }

    // =========================================
    // Unauthorized contextual request
    // =========================================

    @Test
    void shouldRejectUnauthorizedContextTool() {

        when(toolRegistry.isAllowed(
                ChatbotToolName.GET_MY_LEAVE_APPLICATIONS
        )).thenReturn(false);

        var result = service.processQuestion(
                "When was it approved?",
                25L
        );

        assertEquals(false, result.get("success"));
        assertEquals("ACCESS_DENIED", result.get("status"));

        assertNull(result.get("data"));

        verifyNoInteractions(liveDataService);
    }

    // =========================================
    // Ownership rejection
    // =========================================

    @Test
    void shouldHandleApplicationOwnershipRejection() {

        when(liveDataService
                .getMyLeaveApplicationById(99L))
                .thenThrow(new ForbiddenException(
                        "Private application information"
                ));

        var result = service.processQuestion(
                "When was it approved?",
                99L
        );

        assertEquals(false, result.get("success"));
        assertEquals("ACCESS_DENIED", result.get("status"));

        assertNull(result.get("data"));

        assertFalse(
                result.get("message")
                        .toString()
                        .contains(
                                "Private application information"
                        )
        );

        verifyNoInteractions(leaveResponseService);
    }

    // =========================================
    // Invalid application reference
    // =========================================

    @Test
    void shouldHandleInvalidApplicationReference() {

        when(liveDataService
                .getMyLeaveApplicationById(-1L))
                .thenThrow(
                        new IllegalArgumentException(
                                "Invalid ID"
                        )
                );

        var result = service.processQuestion(
                "Check again",
                -1L
        );

        assertEquals(false, result.get("success"));

        assertEquals(
                "INVALID_REQUEST",
                result.get("status")
        );

        assertNull(result.get("data"));
    }

    // =========================================
    // Unavailable data
    // =========================================

    @Test
    void shouldHandleUnavailableToolData() {

        when(toolExecutor.execute(
                eq(ChatbotToolName.GET_MY_ATTENDANCE_SUMMARY),
                anyMap()
        )).thenReturn(null);

        var result = service.processQuestion(
                "What is my attendance percentage?"
        );

        assertEquals(false, result.get("success"));
        assertEquals("NO_DATA", result.get("status"));

        assertNull(result.get("data"));
    }

    // =========================================
    // Safe exception handling
    // =========================================

    @Test
    void shouldHandleUnexpectedToolFailure() {

        when(toolExecutor.execute(
                eq(ChatbotToolName.GET_MY_ATTENDANCE_SUMMARY),
                anyMap()
        )).thenThrow(
                new IllegalStateException(
                        "Internal database information"
                )
        );

        var result = service.processQuestion(
                "What is my attendance percentage?"
        );

        assertEquals(false, result.get("success"));

        assertEquals(
                "PROCESSING_ERROR",
                result.get("status")
        );

        assertNull(result.get("data"));

        assertFalse(
                result.get("message")
                        .toString()
                        .contains(
                                "Internal database information"
                        )
        );
    }

    @Test
    void shouldHandleInvalidToolArguments() {

        when(toolExecutor.execute(
                eq(ChatbotToolName.GET_MY_LEAVE_APPLICATIONS),
                anyMap()
        )).thenThrow(
                new IllegalArgumentException(
                        "Invalid leave date"
                )
        );

        var result = service.processQuestion(
                "Was my leave on 31 February approved?"
        );

        assertEquals(false, result.get("success"));

        assertEquals(
                "INVALID_REQUEST",
                result.get("status")
        );
    }

    // =========================================
    // Question validation
    // =========================================

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void shouldRejectEmptyQuestions(String question) {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.processQuestion(question)
        );

        verifyNoInteractions(
                toolExecutor,
                liveDataService
        );
    }

    @Test
    void shouldRejectOversizedQuestions() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.processQuestion(
                        "a".repeat(501)
                )
        );
    }

    // =========================================
    // Null context falls back to normal execution
    // =========================================

    @Test
    void shouldProcessNormallyWithoutApplicationId() {

        var result = service.processQuestion(
                "Hello",
                null
        );

        assertEquals("GREETING", result.get("status"));

        verifyNoInteractions(liveDataService);
    }

    // =========================================
    // Chatbot capabilities
    // =========================================

    @Test
    void shouldExposeReadOnlyCapabilities() {

        when(toolRegistry.getAvailableTools())
                .thenReturn(List.of());

        var result = service.getCapabilities();

        assertEquals("LEARNER", result.get("role"));
        assertEquals(true, result.get("readOnly"));
        assertEquals("RULE_BASED", result.get("mode"));

        assertNotNull(result.get("availableTools"));
    }

    @Test
    void shouldDelegateSystemPromptConstruction() {

        when(promptService.buildSystemPrompt())
                .thenReturn("Read-only attendance assistant");

        assertEquals(
                "Read-only attendance assistant",
                service.buildSystemPrompt()
        );
    }
    @Test
void shouldHideNonexistentApplicationDetails() {

    when(accountContextService.getCurrentRole())
            .thenReturn(Role.LEARNER);

    when(toolRegistry.isAllowed(
            ChatbotToolName.GET_MY_LEAVE_APPLICATIONS
    )).thenReturn(true);

    when(liveDataService.getMyLeaveApplicationById(999L))
            .thenThrow(
                    new ResourceNotFoundException(
                            "Leave application not found"
                    )
            );

    var result = service.processQuestion(
            "Check again",
            999L
    );

    assertEquals(false, result.get("success"));

    assertEquals(
            "ACCESS_DENIED",
            result.get("status")
    );

    assertNull(result.get("data"));

    verifyNoInteractions(leaveResponseService);
}

    @Test
    void shouldReturnConciseAssignedLearnerCount() {
        when(accountContextService.getCurrentRole()).thenReturn(Role.TRAINER);
        when(toolExecutor.execute(eq(ChatbotToolName.GET_ASSIGNED_LEARNERS), anyMap()))
                .thenReturn(Map.of("totalLearners", 7L, "records", List.of()));
        var result = service.processQuestion("How many learners are assigned to me?");
        assertEquals("SUCCESS", result.get("status"));
        assertEquals("There are currently **7** assigned learners within your authorized access scope.", result.get("message"));
    }

    @Test
    void shouldReturnConciseAcademyBatchCount() {
        when(accountContextService.getCurrentRole()).thenReturn(Role.ADMIN);
        when(toolExecutor.execute(eq(ChatbotToolName.GET_ACADEMY_OVERVIEW), anyMap()))
                .thenReturn(Map.of("totalBatches", 2L, "totalUsers", 11L));
        var result = service.processQuestion("How many batches are there?");
        assertEquals("SUCCESS", result.get("status"));
        assertEquals("There are currently **2** batches within your authorized access scope.", result.get("message"));
    }

    @Test
    void shouldRejectIndividualLearnerCodeLookupWithoutExecutingTool() {
        var result = service.processQuestion("Show attendance details for LRN101");
        assertEquals("ACCESS_DENIED", result.get("status"));
        assertNull(result.get("data"));
        verifyNoInteractions(toolExecutor);
    }

    @Test
    void shouldFormatCalendarWithoutUnassignedDates() {
        when(toolExecutor.execute(eq(ChatbotToolName.GET_MY_CALENDAR), anyMap()))
                .thenReturn(Map.of("month", "2026-12", "records", List.of(
                        Map.of("date", "2026-12-24", "assigned", true, "workingDay", true),
                        Map.of("date", "2026-12-25", "assigned", true, "holiday", true, "holidayName", "Christmas"),
                        Map.of("date", "2026-12-26", "assigned", false))));
        var result = service.processQuestion("Show my calendar");
        assertEquals("SUCCESS", result.get("status"));
        String message = result.get("message").toString();
        assertTrue(message.contains("2026-12-24: Pending"), message);
        assertTrue(message.contains("2026-12-25: Holiday: Christmas"), message);
        assertFalse(message.contains("2026-12-26"), message);
    }
    @Test
    void shouldRetrieveCurrentAcademyPolicies() {
        when(accountContextService.getCurrentRole()).thenReturn(Role.ADMIN);
        when(toolExecutor.execute(eq(ChatbotToolName.GET_APPLICABLE_POLICIES), anyMap()))
                .thenReturn(Map.of("warningTarget", 83, "correctionWindowDays", 4, "timezone", "Asia/Kolkata"));
        var result = service.processQuestion("Show current academy policies.");
        assertEquals("SUCCESS", result.get("status"));
        assertTrue(result.get("message").toString().contains("83"));
        verify(toolExecutor).execute(eq(ChatbotToolName.GET_APPLICABLE_POLICIES), anyMap());
    }

    @Test
    void shouldFormatMonthlyReportHeadingCorrectly() {
        when(accountContextService.getCurrentRole()).thenReturn(Role.ADMIN);
        when(toolExecutor.execute(eq(ChatbotToolName.GET_MONTHLY_REPORT), anyMap()))
                .thenReturn(Map.of("period", "2026-12", "batch", "Java Full Stack Batch"));
        var result = service.processQuestion("Show the monthly attendance report for BATCH001.");
        assertEquals("SUCCESS", result.get("status"));
        assertTrue(result.get("message").toString().startsWith("Attendance report for 2026-12 \u2014 Java Full Stack Batch"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void liveOllamaAddsExplanationToChatbotResponse() throws Exception {
        var llm = new ChatbotLlmService();
        boolean live = "true".equalsIgnoreCase(System.getenv("RUN_OLLAMA_TESTS"));
        org.springframework.test.util.ReflectionTestUtils.setField(llm, "provider", "ollama");
        org.springframework.test.util.ReflectionTestUtils.setField(llm, "model",
                live ? System.getenv("CHATBOT_LLM_MODEL") : "test-model");
        // Exercise the real request and parsing code in CI without requiring a local model server.
        if (!live) {
            var client = mock(java.net.http.HttpClient.class);
            java.net.http.HttpResponse<String> reply = mock(java.net.http.HttpResponse.class);
            when(client.send(any(java.net.http.HttpRequest.class),
                    org.mockito.ArgumentMatchers.<java.net.http.HttpResponse.BodyHandler<String>>any()))
                    .thenReturn(reply);
            when(reply.statusCode()).thenReturn(200);
            when(reply.body()).thenReturn("{\"message\":{\"content\":\"Attendance tracks class participation.\"}}");
            org.springframework.test.util.ReflectionTestUtils.setField(llm, "client", client);
        }
        org.springframework.test.util.ReflectionTestUtils.setField(service, "llmService", llm);
        when(toolExecutor.execute(eq(ChatbotToolName.GET_AVAILABLE_MODULES), anyMap())).thenReturn(List.of(Map.of("moduleName", "Attendance", "description", "Tracks attendance")));
        var result = service.processQuestion("Show available modules");
        assertEquals("SUCCESS", result.get("status"));
        var message = result.get("message").toString();
        if (!live) assertTrue(message.contains("Attendance tracks class participation."));
        assertTrue(message.contains("Attendance"));
        assertTrue(message.contains("AI explanation:"));
    }
    @Test
    void llmRouteUsesFreshAuthorizedAttendance() {
        var llm = mock(ChatbotLlmService.class);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "llmService", llm);
        when(llm.route("xyzzy")).thenReturn(java.util.Optional.of(ChatbotToolName.GET_MY_ATTENDANCE_SUMMARY));
        when(toolExecutor.execute(eq(ChatbotToolName.GET_MY_ATTENDANCE_SUMMARY), anyMap())).thenReturn(
                Map.of("available", true, "attendancePercentage", 92.5, "presentDays", 37, "workingDays", 40),
                Map.of("available", true, "attendancePercentage", 80.0, "presentDays", 32, "workingDays", 40));
                var first = service.processQuestion("xyzzy");
                var second = service.processQuestion("xyzzy");
                assertEquals("SUCCESS", first.get("status"));
                assertTrue(first.get("message").toString().contains("92.5%"));
                assertTrue(second.get("message").toString().contains("80.0%"));
                verify(toolRegistry, times(2)).isAllowed(ChatbotToolName.GET_MY_ATTENDANCE_SUMMARY);
                verify(toolExecutor, times(2)).execute(eq(ChatbotToolName.GET_MY_ATTENDANCE_SUMMARY), anyMap());
        }
@Test
void llmRouteStillRequiresRolePermission() {
        var llm = mock(ChatbotLlmService.class);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "llmService", llm);
        when(llm.route("xyzzy")).thenReturn(java.util.Optional.of(ChatbotToolName.GET_MY_ATTENDANCE_SUMMARY));
        when(toolRegistry.isAllowed(ChatbotToolName.GET_MY_ATTENDANCE_SUMMARY)).thenReturn(false);
        var result = service.processQuestion("xyzzy");
        assertEquals("ACCESS_DENIED", result.get("status"));
        verifyNoInteractions(toolExecutor);
}
@Test
void fallsBackToRulesWhenLlmHasNoRoute() {
        var llm = mock(ChatbotLlmService.class);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "llmService", llm);
        when(llm.route("xyzzy")).thenReturn(java.util.Optional.empty());
        when(toolExecutor.execute(eq(ChatbotToolName.SEARCH_PLATFORM_KNOWLEDGE), anyMap())).thenReturn(Map.of());
        service.processQuestion("xyzzy");
        verify(toolExecutor).execute(eq(ChatbotToolName.SEARCH_PLATFORM_KNOWLEDGE), anyMap());
}

@Test
void dashboardShowsAttendanceLeaveCount() {
        when(accountContextService.getCurrentRole()).thenReturn(Role.ADMIN);
        when(toolExecutor.execute(eq(ChatbotToolName.GET_MY_DASHBOARD), anyMap()))
                        .thenReturn(Map.of("available", true, "todayOnLeave", 3));
        var result = service.processQuestion("show my dashboard");
        assertEquals("SUCCESS", result.get("status"));
        assertTrue(result.get("message").toString().contains("On leave today (attendance):** 3"));
        verify(toolRegistry).isAllowed(ChatbotToolName.GET_MY_DASHBOARD);
}

    @Test void combinedQuestionsUseFreshAuthorizedRecordsWithoutAI() {
        var llm = mock(ChatbotLlmService.class);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "llmService", llm);
        when(toolExecutor.execute(eq(ChatbotToolName.GET_TODAY_ATTENDANCE), anyMap()))
                .thenReturn(Map.of("lateDays", 1), Map.of("presentDays", 1));
        when(toolExecutor.execute(eq(ChatbotToolName.GET_MY_LEAVE_BALANCE), anyMap()))
                .thenReturn(Map.of("totalApprovedLeave", 2));
        when(toolExecutor.execute(eq(ChatbotToolName.GET_UPCOMING_HOLIDAYS), anyMap()))
                .thenReturn(Map.of("holidayCount", 1, "distinctDates", 1, "records", List.of()));
        String question = "Show my attendance today, leave balance and upcoming holidays?";
        String first = service.processQuestion(question).get("message").toString();
        assertTrue(first.contains("Late") && first.contains("Approved leave days") && first.contains("Holiday entries: 1"), first);
        assertTrue(service.processQuestion(question).get("message").toString().contains("Present"));
        verifyNoInteractions(llm);
    }

    @Test void combinedRequestsCheckAllPermissionsBeforeReading() {
        when(toolRegistry.isAllowed(ChatbotToolName.GET_MY_LEAVE_BALANCE)).thenReturn(false);
        assertEquals("ACCESS_DENIED", service.processQuestion("My attendance today and leave balance").get("status"));
        verifyNoInteractions(toolExecutor);
    }

    @Test void failedLookupIsNeverAnEmptyResult() {
        when(toolExecutor.execute(eq(ChatbotToolName.GET_TODAY_ATTENDANCE), anyMap()))
                .thenThrow(new IllegalStateException("private database details"));
        var result = service.processQuestion("Was I late today?");
        assertEquals("PROCESSING_ERROR", result.get("status"));
        assertFalse(result.toString().contains("private database details"));
    }

    @Test void providerExceptionPreservesRuleBasedAnswer() {
        var llm = mock(ChatbotLlmService.class);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "llmService", llm);
        when(llm.route("xyzzy")).thenThrow(new IllegalStateException());
        when(llm.improve(any(), anyString(), anyString())).thenThrow(new IllegalStateException());
        when(toolExecutor.execute(eq(ChatbotToolName.SEARCH_PLATFORM_KNOWLEDGE), anyMap())).thenReturn(Map.of());
        assertEquals("SUCCESS", service.processQuestion("xyzzy").get("status"));
        verify(toolExecutor).execute(eq(ChatbotToolName.SEARCH_PLATFORM_KNOWLEDGE), anyMap());
    }

    @Test void trainerLeaveRosterDistinguishesUnavailableDownloads() {
        when(accountContextService.getCurrentRole()).thenReturn(Role.TRAINER);
        when(toolExecutor.execute(eq(ChatbotToolName.GET_LEAVE_ROSTER), anyMap()))
                .thenReturn(Map.of("summary", "Today", "records", List.of(Map.of("learner", "Example", "document", false))));
        var result = service.processQuestion("List students on leave today");
        assertTrue(result.get("message").toString().contains("No document available to download"));
    }
}
