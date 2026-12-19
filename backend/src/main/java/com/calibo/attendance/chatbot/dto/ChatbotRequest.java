package com.calibo.attendance.chatbot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Positive;

public record ChatbotRequest(

        @NotBlank(message = "Question is required.")
        @Size(
                max = 500,
                message = "Question cannot exceed 500 characters."
        )
        String question,

        @Size(
                max = 80,
                message = "Previous tool cannot exceed 80 characters."
        )
        String previousTool,

        @Positive(
                message = "Previous application ID must be positive."
        )
        Long previousApplicationId

) {

    // Maintain compatibility with existing callers.

    public ChatbotRequest(String question) {

        this(question, null, null);
    }

    public ChatbotRequest(
            String question,
            String previousTool
    ) {

        this(question, previousTool, null);
    }
}