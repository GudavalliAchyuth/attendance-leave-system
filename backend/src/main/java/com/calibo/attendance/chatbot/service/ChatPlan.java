package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.chatbot.tools.ChatbotToolName;
import com.fasterxml.jackson.databind.*;
import java.util.*;

record ChatPlan(List<ChatbotToolName> tools, boolean followUp) {
    private static final ObjectReader JSON = new ObjectMapper().reader()
            .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .with(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY);

    static Optional<ChatPlan> parse(String output) {
        try {
            var node = JSON.readTree(output);
            if (!node.isObject() || node.size() != 2 || !node.path("followUp").isBoolean()
                    || !node.path("tools").isArray() || node.get("tools").size() > 3) return Optional.empty();
            var tools = new LinkedHashSet<ChatbotToolName>();
            for (var name : node.get("tools")) {
                if (!name.isTextual() || !tools.add(ChatbotToolName.valueOf(name.textValue()))) return Optional.empty();
            }
            return Optional.of(new ChatPlan(List.copyOf(tools), node.get("followUp").booleanValue()));
        } catch (java.io.IOException | IllegalArgumentException malformed) {
            return Optional.empty();
        }
    }
}
