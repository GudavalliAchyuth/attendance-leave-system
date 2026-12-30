package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.chatbot.tools.ChatbotToolName;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class ChatRoutingUpgradeTest {
    private final LocalDate today = LocalDate.of(2026,12,30);

    @Test void windows() {
        assertEquals("2027-01-01 through 2027-01-31",ChatWindow.parse("next month",today,true).toString());
        assertEquals("2024-02-01 through 2024-02-29",ChatWindow.parse("February 2024",today,true).toString());
        assertEquals("2026-12-28 through 2027-01-03",ChatWindow.parse("this week",today,false).toString());
        assertEquals("all dates",ChatWindow.parse("documents LRN101",today,false).toString());
        assertEquals("2026-12-30 through 2027-01-28",ChatWindow.parse("holidays",today,true).toString());
        assertThrows(IllegalArgumentException.class,()->ChatWindow.parse("today or tomorrow",today,false));
    }

    @Test void limitedRouting() {
        assertEquals("leave documents",ChatbotLlmService.tokens("Achyuth LRN101 leave documents 2026-01-02"));
        assertEquals(ChatbotToolName.GET_LEAVE_ROSTER,ChatbotLlmService.parseRoute("ROSTER").orElseThrow());
        assertTrue(ChatbotLlmService.parseRoute("ROSTER and DAILY").isEmpty());
        assertTrue(ChatbotLlmService.parseRoute("DELETE").isEmpty());
    }
}
