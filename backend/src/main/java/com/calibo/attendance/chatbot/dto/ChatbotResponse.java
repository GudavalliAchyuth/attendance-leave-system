
package com.calibo.attendance.chatbot.dto;

import java.time.Instant;
import java.util.Map;

public record ChatbotResponse(

        boolean success,

        String status,

        String message,

        String tool,

        Object data,

        Instant generatedAt,
        String answerSource

) {

    public ChatbotResponse(boolean success, String status, String message, String tool,
            Object data, Instant generatedAt) {
        this(success, status, message, tool, data, generatedAt,
                success && !"CLARIFICATION_REQUIRED".equals(status) ? "RULES" : "SYSTEM");
    }

    public static ChatbotResponse from(
            Map<String, Object> result
    ) {

        return new ChatbotResponse(

                Boolean.TRUE.equals(
                        result.get("success")
                ),

                (String) result.get("status"),

                (String) result.get("message"),

                (String) result.get("tool"),

                result.get("data"),

                result.get("generatedAt") instanceof Instant instant
                        ? instant
                        : Instant.now()
        );
    }
}
