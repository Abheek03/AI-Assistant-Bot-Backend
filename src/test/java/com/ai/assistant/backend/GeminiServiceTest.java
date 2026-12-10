package com.ai.assistant.backend;

import com.ai.assistant.backend.ai.GeminiProperties;
import com.ai.assistant.backend.ai.GeminiService;
import com.ai.assistant.backend.ai.PromptBuilder;
import com.ai.assistant.backend.ai.ToolExecutor;
import com.ai.assistant.backend.ai.dto.GeminiRequest;
import com.ai.assistant.backend.ai.dto.GeminiResponse;
import com.ai.assistant.backend.response.BusinessConfigResponse;
import com.ai.assistant.backend.service.BusinessConfigService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GeminiServiceTest {

    @Mock
    private ToolExecutor toolExecutor;

    @Mock
    private PromptBuilder promptBuilder;

    @Mock
    private BusinessConfigService businessConfigService;

    private GeminiProperties properties;
    private UUID tenantId;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        properties = new GeminiProperties();
        properties.setKey("AIzaSyMockKeyForUnitTesting");
        properties.setModel("gemini-1.5-flash");
        properties.setBaseUrl("https://generativelanguage.googleapis.com/v1beta");
    }

    @Test
    @DisplayName("GeminiService successfully parses model text response")
    void testChatTextResponse() {
        when(businessConfigService.getConfig(any(UUID.class)))
                .thenReturn(BusinessConfigResponse.builder()
                        .businessName("Bistro Grand")
                        .policiesAndFaq("Smart casual")
                        .build());
        when(promptBuilder.buildSystemInstruction(any()))
                .thenReturn("System instructions for Bistro Grand");

        String simulatedResponseBody = """
                {
                  "candidates": [
                    {
                      "content": {
                        "role": "model",
                        "parts": [
                          {
                            "text": "Hello! I would be delighted to assist you with a table reservation at Bistro Grand."
                          }
                        ]
                      },
                      "finishReason": "STOP"
                    }
                  ]
                }
                """;

        ExchangeFunction exchangeFunction = request -> Mono.just(
                ClientResponse.create(HttpStatus.OK)
                        .header("Content-Type", "application/json")
                        .body(simulatedResponseBody)
                        .build()
        );

        WebClient.Builder webClientBuilder = WebClient.builder().exchangeFunction(exchangeFunction);
        GeminiService geminiService = new GeminiService(properties, webClientBuilder, toolExecutor, promptBuilder, businessConfigService);

        String reply = geminiService.chat(tenantId, "sess-123", List.of(), "Hello!");

        assertNotNull(reply);
        assertEquals("Hello! I would be delighted to assist you with a table reservation at Bistro Grand.", reply);
        verify(promptBuilder).buildSystemInstruction(any());
        verify(businessConfigService).getConfig(eq(tenantId));
    }

    @Test
    @DisplayName("GeminiService executes tool when model returns functionCall and returns final text")
    void testChatWithToolCallLoop() {
        when(businessConfigService.getConfig(any(UUID.class)))
                .thenReturn(BusinessConfigResponse.builder().businessName("Bistro Grand").build());
        when(promptBuilder.buildSystemInstruction(any()))
                .thenReturn("System prompt");

        when(toolExecutor.execute(eq("check_availability"), any(), eq(tenantId), eq("sess-tool")))
                .thenReturn(Map.of("status", "SUCCESS", "available", true));

        String toolCallJson = """
                {
                  "candidates": [
                    {
                      "content": {
                        "role": "model",
                        "parts": [
                          {
                            "functionCall": {
                              "name": "check_availability",
                              "args": {
                                "date": "2026-10-10",
                                "partySize": 2
                              }
                            }
                          }
                        ]
                      }
                    }
                  ]
                }
                """;

        String finalReplyJson = """
                {
                  "candidates": [
                    {
                      "content": {
                        "role": "model",
                        "parts": [
                          {
                            "text": "Yes, we have tables available for 2 on that date!"
                          }
                        ]
                      }
                    }
                  ]
                }
                """;

        var callCount = new int[]{0};
        ExchangeFunction exchangeFunction = request -> {
            callCount[0]++;
            String body = callCount[0] == 1 ? toolCallJson : finalReplyJson;
            return Mono.just(
                    ClientResponse.create(HttpStatus.OK)
                            .header("Content-Type", "application/json")
                            .body(body)
                            .build()
            );
        };

        WebClient.Builder webClientBuilder = WebClient.builder().exchangeFunction(exchangeFunction);
        GeminiService geminiService = new GeminiService(properties, webClientBuilder, toolExecutor, promptBuilder, businessConfigService);

        String reply = geminiService.chat(tenantId, "sess-tool", List.of(), "Do you have a table for 2?");

        assertEquals("Yes, we have tables available for 2 on that date!", reply);
        verify(toolExecutor, times(1)).execute(eq("check_availability"), any(), eq(tenantId), eq("sess-tool"));
    }

    @Test
    @DisplayName("GeminiService handles HTTP 400 or network failure gracefully")
    void testChatHandlesApiErrorGracefully() {
        when(businessConfigService.getConfig(any(UUID.class)))
                .thenReturn(BusinessConfigResponse.builder().businessName("Bistro Grand").build());
        when(promptBuilder.buildSystemInstruction(any()))
                .thenReturn("System prompt");

        ExchangeFunction exchangeFunction = request -> Mono.just(
                ClientResponse.create(HttpStatus.BAD_REQUEST)
                        .header("Content-Type", "application/json")
                        .body("{\"error\": {\"message\": \"API key invalid\"}}")
                        .build()
        );

        WebClient.Builder webClientBuilder = WebClient.builder().exchangeFunction(exchangeFunction);
        GeminiService geminiService = new GeminiService(properties, webClientBuilder, toolExecutor, promptBuilder, businessConfigService);

        String reply = geminiService.chat(tenantId, "sess-err", List.of(), "Hello");

        assertNotNull(reply);
        assertTrue(reply.contains("[HANDOFF]") || reply.contains("unable to process your request"),
                "Expected graceful fallback or handoff response, but got: " + reply);
    }
}
