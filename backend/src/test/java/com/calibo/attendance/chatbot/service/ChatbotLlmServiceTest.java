package com.calibo.attendance.chatbot.service;

import com.calibo.attendance.chatbot.tools.ChatbotToolName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ChatbotLlmServiceTest {
    private ChatbotLlmService service;
    private HttpClient client;

    @BeforeEach
    void setup() {
        service = new ChatbotLlmService();
        client = mock(HttpClient.class);
        ReflectionTestUtils.setField(service, "client", client);
        ReflectionTestUtils.setField(service, "provider", "ollama");
        ReflectionTestUtils.setField(service, "model", "test-model");
        ReflectionTestUtils.setField(service, "apiKey", "test-key");

    }

    @Test
    void blocksPrivateToolsAndCloudByDefault() {
        assertTrue(service.improve(ChatbotToolName.GET_ACADEMY_OVERVIEW, "count", "3").isEmpty());
        ReflectionTestUtils.setField(service, "provider", "openrouter");
        assertTrue(service.improve(ChatbotToolName.GET_AVAILABLE_MODULES, "modules", "reference").isEmpty());
        verifyNoInteractions(client);

    }

    @Test
    void parsesLocalResponseAndFallsBackOnHttpError() throws Exception {
        HttpResponse<String> response = mock(HttpResponse.class);
        when(client.send(any(HttpRequest.class), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(response);
        when(response.statusCode()).thenReturn(200, 500);
        when(response.body()).thenReturn("{\"message\":{\"content\":\"explanation\"}}");
        assertEquals("explanation",
                service.improve(ChatbotToolName.GET_AVAILABLE_MODULES, "modules", "reference").orElseThrow());
        assertTrue(service.improve(ChatbotToolName.GET_AVAILABLE_MODULES, "modules", "reference").isEmpty());

    }

    @Test
    void parsesCloudResponseWhenEnabled() throws Exception {
        ReflectionTestUtils.setField(service, "provider", "openrouter");
        ReflectionTestUtils.setField(service, "allowCloud", true);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(client.send(any(HttpRequest.class), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(response);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("{\"choices\":[{\"message\":{\"content\":\"cloud explanation\"}}]}");
        assertEquals("cloud explanation",
                service.improve(ChatbotToolName.GET_AVAILABLE_MODULES, "private question", "reference").orElseThrow());
        var captor = org.mockito.ArgumentCaptor.forClass(HttpRequest.class);
        verify(client).send(captor.capture(), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any());
        assertEquals("https://openrouter.ai/api/v1/chat/completions", captor.getValue().uri().toString());
        assertEquals("Bearer test-key", captor.getValue().headers().firstValue("Authorization").orElseThrow());

    }
}