package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.chatbot.tools.ChatbotToolName;
import com.calibo.attendance.chatbot.tools.ChatbotToolRegistry;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChatbotLiveIntentCorrectionTest {
    private final ChatbotIntentService intent = new ChatbotIntentService();
    @Test void batchCount() { assertEquals(ChatbotToolName.GET_ACADEMY_OVERVIEW, intent.identifyIntent("How many batches are there?").toolName()); }
    @Test void academyActivities() { assertEquals(ChatbotToolName.GET_ACADEMY_RECENT_CHANGES, intent.identifyIntent("Show recent academy activities.").toolName()); }
    @Test void currentPolicies() { assertEquals(ChatbotToolName.GET_APPLICABLE_POLICIES, intent.identifyIntent("What are the current attendance policies?").toolName()); }
    @Test void explicitLeaveStatusOverridesPendingContext() {
        var registry = mock(ChatbotToolRegistry.class);
        when(registry.isAllowed(ChatbotToolName.GET_PENDING_LEAVE_APPLICATIONS)).thenReturn(true);
        var context = new ChatbotConversationContextService(registry);
        for (String status : java.util.List.of("approved", "rejected", "cancelled")) {
            String question = "How many " + status + " leave applications are there?";
            var selected = intent.identifyIntent(context.resolveQuestion(question, "GET_PENDING_LEAVE_APPLICATIONS"));
            assertEquals(ChatbotToolName.GET_SCOPED_LEAVE_COUNT, selected.toolName());
            assertEquals(status.toUpperCase(java.util.Locale.ROOT), selected.arguments().get("status"));
        }
    }
    @Test void exactBatchNameReport() {
        var selected = intent.identifyIntent("Show monthly report for Java Full Stack Batch.");
        assertEquals(ChatbotToolName.GET_MONTHLY_REPORT, selected.toolName());
        assertEquals("java full stack batch", selected.arguments().get("batchCode"));
    }
    @Test void namedBatchWithDate() {
        var selected = intent.identifyIntent("Show daily report for AI ML Batch on 2026-12-21");
        assertEquals("ai ml batch", selected.arguments().get("batchCode"));
        assertEquals("2026-12-21", selected.arguments().get("period"));
    }
    @Test void learnerCountOverridesBatchContext() {
        var registry = mock(ChatbotToolRegistry.class);
        when(registry.isAllowed(ChatbotToolName.GET_MY_BATCHES)).thenReturn(true);
        var context = new ChatbotConversationContextService(registry);
        assertEquals(ChatbotToolName.GET_ASSIGNED_LEARNERS, intent.identifyIntent(context.resolveQuestion("How many learners are assigned to me?", "GET_MY_BATCHES")).toolName());
    }
    @Test void academyUserCount() {
        assertEquals(ChatbotToolName.GET_ACADEMY_OVERVIEW, intent.identifyIntent("How many users are there in the entire academy?").toolName());
    }
    @Test void personalPendingCount() {
        assertEquals(ChatbotToolName.GET_MY_LEAVE_APPLICATIONS, intent.identifyIntent("How many pending leaves do I have?").toolName());
    }
    @Test void academyPoliciesOverrideReportContext() {
        var registry = mock(ChatbotToolRegistry.class);
        when(registry.isAllowed(ChatbotToolName.GET_MONTHLY_REPORT)).thenReturn(true);
        var context = new ChatbotConversationContextService(registry);
        String question = "Show current academy policies.";
        assertEquals(ChatbotToolName.GET_APPLICABLE_POLICIES, intent.identifyIntent(question).toolName());
        assertEquals(ChatbotToolName.GET_APPLICABLE_POLICIES,
                intent.identifyIntent(context.resolveQuestion(question, "GET_MONTHLY_REPORT")).toolName());
    }

}
