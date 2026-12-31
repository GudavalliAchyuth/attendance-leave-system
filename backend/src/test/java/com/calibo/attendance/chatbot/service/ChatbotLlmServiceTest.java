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
        when(client.sendAsync(any(HttpRequest.class), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(java.util.concurrent.CompletableFuture.completedFuture(response));
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("{\"choices\":[{\"message\":{\"content\":\"cloud explanation\"}}]}");
        assertEquals("cloud explanation",
                service.improve(ChatbotToolName.GET_AVAILABLE_MODULES, "private question", "reference").orElseThrow());
        var captor = org.mockito.ArgumentCaptor.forClass(HttpRequest.class);
        verify(client).sendAsync(captor.capture(), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any());
        assertEquals("https://openrouter.ai/api/v1/chat/completions", captor.getValue().uri().toString());
        assertEquals("Bearer test-key", captor.getValue().headers().firstValue("Authorization").orElseThrow());

    }
    @Test
    void routeAcceptsOnlyKnownLabels() {
        assertEquals(ChatbotToolName.GET_MY_ATTENDANCE_SUMMARY, ChatbotLlmService.parseRoute(" ATTENDANCE ").orElseThrow());
        assertEquals(ChatbotToolName.GET_MY_LEAVE_APPLICATIONS, ChatbotLlmService.parseRoute("LEAVE").orElseThrow());
        assertEquals(ChatbotToolName.GET_UPCOMING_HOLIDAYS, ChatbotLlmService.parseRoute("HOLIDAYS").orElseThrow());
        assertEquals(ChatbotToolName.GET_TODAY_ATTENDANCE, ChatbotLlmService.parseRoute("TODAY").orElseThrow());
        assertEquals(ChatbotToolName.GET_MY_ATTENDANCE_HISTORY, ChatbotLlmService.parseRoute("HISTORY").orElseThrow());
        assertEquals(ChatbotToolName.GET_MY_LEAVE_BALANCE, ChatbotLlmService.parseRoute("BALANCE").orElseThrow());
        assertEquals(ChatbotToolName.GET_PENDING_LEAVE_APPLICATIONS, ChatbotLlmService.parseRoute("PENDING").orElseThrow());
        assertEquals(ChatbotToolName.GET_MY_BATCHES, ChatbotLlmService.parseRoute("BATCHES").orElseThrow());
        assertEquals(ChatbotToolName.GET_ASSIGNED_LEARNERS, ChatbotLlmService.parseRoute("LEARNERS").orElseThrow());
        assertEquals(ChatbotToolName.GET_ACADEMY_OVERVIEW, ChatbotLlmService.parseRoute("OVERVIEW").orElseThrow());
        assertEquals(ChatbotToolName.GET_APPLICABLE_POLICIES, ChatbotLlmService.parseRoute("POLICIES").orElseThrow());
        assertEquals(ChatbotToolName.GET_MY_DASHBOARD, ChatbotLlmService.parseRoute("DASHBOARD").orElseThrow());
        assertEquals(ChatbotToolName.GET_AVAILABLE_MODULES, ChatbotLlmService.parseRoute("FEATURES").orElseThrow());
        assertEquals(ChatbotToolName.GET_LATEST_PLATFORM_UPDATES, ChatbotLlmService.parseRoute("UPDATES").orElseThrow());
        assertEquals(ChatbotToolName.GET_MY_PROFILE, ChatbotLlmService.parseRoute("PROFILE").orElseThrow());
        assertEquals(ChatbotToolName.GET_MY_NOTIFICATIONS, ChatbotLlmService.parseRoute("NOTIFICATIONS").orElseThrow());
        assertEquals(ChatbotToolName.GET_MY_CALENDAR, ChatbotLlmService.parseRoute("CALENDAR").orElseThrow());
        assertEquals(ChatbotToolName.GET_MY_TRAINERS, ChatbotLlmService.parseRoute("TRAINERS").orElseThrow());
        assertEquals(ChatbotToolName.GET_MY_RECENT_CHANGES, ChatbotLlmService.parseRoute("CHANGES").orElseThrow());
        assertTrue(ChatbotLlmService.parseRoute("NONE").isEmpty());
        assertTrue(ChatbotLlmService.parseRoute("ATTENDANCE and LEAVE").isEmpty());
        assertTrue(ChatbotLlmService.parseRoute(null).isEmpty());
    }
    @Test
    void cloudRoutingRequiresSeparateOptIn() {
        ReflectionTestUtils.setField(service, "provider", "openrouter");
        ReflectionTestUtils.setField(service, "allowCloud", true);
        assertTrue(service.route("How am I doing?").isEmpty());
        verifyNoInteractions(client);
    }

    @Test
    void localRoutingFallsBackOnUnsupportedOutputAndHttpError() throws Exception {
        HttpResponse<String> response = mock(HttpResponse.class);
        when(client.send(any(HttpRequest.class), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(response);
        when(response.statusCode()).thenReturn(200, 200, 500);
        when(response.body()).thenReturn("{\"message\":{\"content\":\"ATTENDANCE\"}}",
                "{\"message\":{\"content\":\"unexpected\"}}");
        assertEquals(ChatbotToolName.GET_MY_ATTENDANCE_SUMMARY, service.route("How am I doing?").orElseThrow());
        assertTrue(service.route("How am I doing?").isEmpty());
        assertTrue(service.route("How am I doing?").isEmpty());
    }
    @Test void cloudOptInStillKeepsLearnerRecordsLocal() {
        ReflectionTestUtils.setField(service, "provider", "openrouter");
        ReflectionTestUtils.setField(service, "allowCloud", true);
        ReflectionTestUtils.setField(service, "allowQuestionCloud", true);
        for (var tool : java.util.List.of(ChatbotToolName.GET_TODAY_ATTENDANCE,
                ChatbotToolName.GET_LEARNER_DETAILS, ChatbotToolName.GET_LEAVE_ROSTER,
                ChatbotToolName.GET_MY_LEAVE_BALANCE)) {
            assertTrue(service.improve(tool, "show records", "private record").isEmpty());
        }
        verifyNoInteractions(client);
    }

    @Test void openRouterFailuresAndInvalidOutputReturnNoRoute() {
        ReflectionTestUtils.setField(service, "provider", "openrouter");
        ReflectionTestUtils.setField(service, "allowCloud", true);
        ReflectionTestUtils.setField(service, "allowQuestionCloud", true);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(429, 503, 200);
        when(response.body()).thenReturn("invalid", "{\"choices\":[{\"finish_reason\":\"length\",\"message\":{\"content\":\"TODAY\"}}]}",
                "{\"choices\":[{\"finish_reason\":\"stop\",\"message\":{\"content\":\"TODAY\"}}]}");
        when(client.sendAsync(any(HttpRequest.class), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(java.util.concurrent.CompletableFuture.failedFuture(new java.net.http.HttpTimeoutException("timeout")))
                .thenReturn(java.util.concurrent.CompletableFuture.completedFuture(response));
        assertTrue(service.route("Mark attendance today").isEmpty());
        assertTrue(service.route("Attendance for LRN123").isEmpty());
        verifyNoInteractions(client);
        for (int i = 0; i < 5; i++) assertTrue(service.route("my attendance today").isEmpty());
        assertEquals(ChatbotToolName.GET_TODAY_ATTENDANCE, service.route("my attendance today").orElseThrow());
    }

    @Test void firstModeCloudHandlesTimeoutHttpFailuresAndIncompleteGeneration() {
        ReflectionTestUtils.setField(service, "provider", "openrouter");
        ReflectionTestUtils.setField(service, "allowCloud", true);
        ReflectionTestUtils.setField(service, "allowQuestionCloud", true);
        ReflectionTestUtils.setField(service, "allowContextCloud", true);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(429, 503, 200);
        when(response.body()).thenReturn("bad json",
                "{\"choices\":[{\"finish_reason\":\"length\",\"message\":{\"content\":\"partial\"}}]}",
                "{\"choices\":[{\"finish_reason\":\"stop\",\"message\":{\"content\":\"Complete answer\"}}]}");
        when(client.sendAsync(any(HttpRequest.class), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(java.util.concurrent.CompletableFuture.failedFuture(new java.net.http.HttpTimeoutException("timeout")))
                .thenReturn(java.util.concurrent.CompletableFuture.completedFuture(response));
        var input = java.util.Map.of("question", "What does pending mean?");
        for (int i = 0; i < 5; i++) assertTrue(service.complete("Answer", input).isEmpty());
        assertEquals("Complete answer", service.complete("Answer", input).orElseThrow());
        verify(response, times(3)).body(); // Never inspect the two HTTP error bodies.
    }

    @Test void cloudWaitsForSlowAnswersButCancelsStalledBodies() {
        ReflectionTestUtils.setField(service, "provider", "openrouter");
        ReflectionTestUtils.setField(service, "allowCloud", true);
        ReflectionTestUtils.setField(service, "allowQuestionCloud", true);
        ReflectionTestUtils.setField(service, "allowContextCloud", true);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("""
                {"choices":[{"finish_reason":"stop","message":{"content":"Complete answer"}}]}
                """);
        // Simulate a stalled plan and an eight-second answer without sleeping in CI.
        var stalled = new java.util.concurrent.CompletableFuture<HttpResponse<String>>() {
            @Override public HttpResponse<String> get(long timeout, java.util.concurrent.TimeUnit unit)
                    throws java.util.concurrent.TimeoutException {
                assertEquals(12000, unit.toMillis(timeout));
                throw new java.util.concurrent.TimeoutException();
            }
        };
        var slow = new java.util.concurrent.CompletableFuture<HttpResponse<String>>() {
            @Override public HttpResponse<String> get(long timeout, java.util.concurrent.TimeUnit unit)
                    throws java.util.concurrent.TimeoutException {
                if (unit.toMillis(timeout) < 8000) throw new java.util.concurrent.TimeoutException();
                assertEquals(16000, unit.toMillis(timeout));
                complete(response);
                return response;
            }
        };
        when(client.sendAsync(any(HttpRequest.class), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(stalled).thenReturn(slow);
        assertTrue(service.complete("Plan", java.util.Map.of("availableTools", java.util.List.of("OVERVIEW"))).isEmpty());
        assertTrue(stalled.isCancelled());
        assertEquals("Complete answer", service.complete("Answer", java.util.Map.of("question", "Totals?")).orElseThrow());
        var requests = org.mockito.ArgumentCaptor.forClass(HttpRequest.class);
        verify(client, times(2)).sendAsync(requests.capture(), any());
        assertEquals(java.time.Duration.ofSeconds(12), requests.getAllValues().get(0).timeout().orElseThrow());
        assertEquals(java.time.Duration.ofSeconds(16), requests.getAllValues().get(1).timeout().orElseThrow());
    }

    private java.util.concurrent.CompletableFuture<HttpResponse<String>> cloud(int status, String answer) {
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(status);
        when(response.body()).thenReturn("""
                {"choices":[{"finish_reason":"stop","message":{"content":"%s"}}]}
                """.formatted(answer));
        return java.util.concurrent.CompletableFuture.completedFuture(response);
    }

    private void freeRouter() {
        ReflectionTestUtils.setField(service, "provider", "openrouter");
        ReflectionTestUtils.setField(service, "model", "openrouter/free");
        ReflectionTestUtils.setField(service, "allowCloud", true);
        ReflectionTestUtils.setField(service, "allowQuestionCloud", true);
        ReflectionTestUtils.setField(service, "allowContextCloud", true);
    }

    @Test void freeChainRequiresContextPermissionAndNeverAddsPaidModels() {
        freeRouter();
        assertEquals(java.util.List.of("openrouter/free", "google/gemma-4-26b-a4b-it:free",
                "google/gemma-4-31b-it:free"), service.freeModels(false));
        assertEquals(java.util.List.of(ChatbotLlmService.GEMMA_31, ChatbotLlmService.GEMMA_26), service.freeModels(true));
        ReflectionTestUtils.setField(service, "allowContextCloud", false);
        assertTrue(service.freeModels(true).isEmpty());
        assertTrue(service.complete("Answer", java.util.Map.of()).isEmpty());
        verifyNoInteractions(client);
    }

    @Test void rejectedAnswerAndTimedOutPlanCanRecoverWithoutRepeatingDataReads() {
        freeRouter();
        var wrong = cloud(200, "wrong");
        var right = cloud(200, "right");
        when(client.sendAsync(any(HttpRequest.class), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(wrong).thenReturn(right)
                .thenReturn(java.util.concurrent.CompletableFuture.failedFuture(new java.net.http.HttpTimeoutException("slow")))
                .thenReturn(right);
        assertEquals("right", service.complete("Answer", java.util.Map.of(), "right"::equals).orElseThrow());
        assertEquals("right", service.complete("Plan", java.util.Map.of("availableTools",
                java.util.List.of("OVERVIEW")), "right"::equals).orElseThrow());
        verify(client, times(4)).sendAsync(any(), any());
    }

    @Test void finalRateLimitStopsImmediatelyAndInvalidAlternativesAreBounded() {
        freeRouter();
        var limited = cloud(429, "");
        var wrong = cloud(200, "wrong");
        when(client.sendAsync(any(HttpRequest.class), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(limited).thenReturn(wrong);
        assertTrue(service.complete("Answer", java.util.Map.of()).isEmpty());
        verify(client).sendAsync(any(), any());
        assertTrue(service.complete("Answer", java.util.Map.of(), "right"::equals).isEmpty());
        verify(client, times(3)).sendAsync(any(), any());
    }

    private void enableGroq() {
        freeRouter();
        ReflectionTestUtils.setField(service, "groqKey", "secondary-test-key");
        ReflectionTestUtils.setField(service, "groqEnabled", true);
    }

    @Test void groqRecoversPlanAndAnswerWithSeparateKeysAndCompatibleSchema() throws Exception {
        enableGroq();
        var limited = cloud(429, "");
        var valid = cloud(200, "accepted");
        var rejected = cloud(200, "unsupported");
        when(client.sendAsync(any(HttpRequest.class), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(limited).thenReturn(valid).thenReturn(rejected).thenReturn(valid);
        assertEquals("accepted", service.complete("Plan", java.util.Map.of("availableTools",
                java.util.List.of("OVERVIEW")), "accepted"::equals).orElseThrow());
        assertEquals("accepted", service.complete("Answer", java.util.Map.of(), "accepted"::equals).orElseThrow());
        var requests = org.mockito.ArgumentCaptor.forClass(HttpRequest.class);
        verify(client, times(4)).sendAsync(requests.capture(), any());
        int i = 0;
        for (var request : requests.getAllValues()) {
            boolean groq = i % 2 == 1;
            assertEquals(groq ? "https://api.groq.com/openai/v1/chat/completions"
                    : "https://openrouter.ai/api/v1/chat/completions", request.uri().toString());
            assertEquals(java.util.List.of(groq ? "Bearer secondary-test-key" : "Bearer test-key"),
                    request.headers().allValues("Authorization"));
            var subscriber = HttpResponse.BodySubscribers.ofString(java.nio.charset.StandardCharsets.UTF_8);
            request.bodyPublisher().orElseThrow().subscribe(new java.util.concurrent.Flow.Subscriber<java.nio.ByteBuffer>() {
                public void onSubscribe(java.util.concurrent.Flow.Subscription s) { subscriber.onSubscribe(s); }
                public void onNext(java.nio.ByteBuffer b) { subscriber.onNext(java.util.List.of(b)); }
                public void onError(Throwable t) { subscriber.onError(t); }
                public void onComplete() { subscriber.onComplete(); }
            });
            String json = subscriber.getBody().toCompletableFuture().get(2, java.util.concurrent.TimeUnit.SECONDS);
            var body = new com.fasterxml.jackson.databind.ObjectMapper().readTree(json);
            assertFalse(json.contains("test-key"));
            assertEquals(!groq, body.has("models"));
            assertEquals(i < 2, body.has("response_format"));
            if (groq) {
                assertEquals("openai/gpt-oss-20b", body.path("model").asText());
                assertFalse(body.has("max_tokens"));
                assertEquals(950, body.path("max_completion_tokens").asInt());
                assertFalse(body.path("include_reasoning").asBoolean(true));
            }
            i++;
        }
    }

    @Test void groqNeverReceivesSuccessfulPrimaryOrUnapprovedContext() {
        enableGroq();
        var ok = cloud(200, "ok");
        when(client.sendAsync(any(HttpRequest.class), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(ok);
        assertEquals("ok", service.complete("Answer", java.util.Map.of()).orElseThrow());
        ReflectionTestUtils.setField(service, "allowContextCloud", false);
        assertTrue(service.complete("Answer", java.util.Map.of()).isEmpty());
        verify(client).sendAsync(argThat(r -> r.uri().getHost().equals("openrouter.ai")), any());
        verifyNoMoreInteractions(client);
    }

    @Test void groqRespectsValidationAndStopsAfterBothProvidersFail() {
        enableGroq();
        var limited = cloud(429, "");
        var wrong = cloud(200, "incorrect");
        when(client.sendAsync(any(HttpRequest.class), org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<String>>any()))
                .thenReturn(limited).thenReturn(wrong).thenReturn(limited);
        assertTrue(service.complete("Answer", java.util.Map.of(), "verified"::equals).isEmpty());
        assertTrue(service.complete("Answer", java.util.Map.of()).isEmpty());
        verify(client, times(4)).sendAsync(any(), any());
    }
}
