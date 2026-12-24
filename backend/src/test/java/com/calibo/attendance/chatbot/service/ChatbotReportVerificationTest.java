package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.chatbot.tools.ChatbotToolName;
import com.calibo.attendance.chatbot.tools.ChatbotToolRegistry;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChatbotReportVerificationTest {
    private final ChatbotToolRegistry registry = mock(ChatbotToolRegistry.class);
    private final ChatbotConversationContextService context = new ChatbotConversationContextService(registry);

    @Test
    void dailyFollowUpRetainsReportTopic() {
        when(registry.isAllowed(ChatbotToolName.GET_DAILY_REPORT)).thenReturn(true);
        assertEquals("daily attendance report What about yesterday?",
                context.resolveQuestion("What about yesterday?", "GET_DAILY_REPORT"));
    }

    @Test
    void monthlyFollowUpRetainsReportTopic() {
        when(registry.isAllowed(ChatbotToolName.GET_MONTHLY_REPORT)).thenReturn(true);
        assertEquals("monthly attendance report What about last month?",
                context.resolveQuestion("What about last month?", "GET_MONTHLY_REPORT"));
    }

    @Test
    void personalReportFollowUpRetainsTopic() {
        when(registry.isAllowed(ChatbotToolName.GET_MY_REPORT)).thenReturn(true);
        assertEquals("my personal attendance report for 2026-11",
                context.resolveQuestion("for 2026-11", "GET_MY_REPORT"));
    }

    @Test
    void deniedReportContextIsNotReused() {
        when(registry.isAllowed(ChatbotToolName.GET_MONTHLY_REPORT)).thenReturn(false);
        assertEquals("What about last month?",
                context.resolveQuestion("What about last month?", "GET_MONTHLY_REPORT"));
    }

    @Test
    void dailyReportDoesNotInterpretMonthAsDay() {
        when(registry.isAllowed(ChatbotToolName.GET_DAILY_REPORT)).thenReturn(true);
        assertEquals("What about last month?",
                context.resolveQuestion("What about last month?", "GET_DAILY_REPORT"));
    }

    @Test
    void newTopicDoesNotReuseReportContext() {
        when(registry.isAllowed(ChatbotToolName.GET_MONTHLY_REPORT)).thenReturn(true);
        assertEquals("Show my leave history",
                context.resolveQuestion("Show my leave history", "GET_MONTHLY_REPORT"));
    }
}
