package com.ai.assistant.backend;

import com.ai.assistant.backend.ai.AiClient;
import com.ai.assistant.backend.ai.AiProperties;
import com.ai.assistant.backend.ai.AiRouterService;
import com.ai.assistant.backend.ai.PromptBuilder;
import com.ai.assistant.backend.response.BusinessConfigResponse;
import com.ai.assistant.backend.service.BusinessConfigService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AiRouterServiceTest {

    @Mock
    private PromptBuilder promptBuilder;

    @Mock
    private BusinessConfigService businessConfigService;

    @Mock
    private AiClient groqClient;

    @Mock
    private AiClient geminiClient;

    private AiProperties aiProperties;
    private UUID tenantId;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        aiProperties = new AiProperties();
        aiProperties.setProvider("groq");
        aiProperties.setFallbackProvider("gemini");

        when(groqClient.getProviderName()).thenReturn("groq");
        when(geminiClient.getProviderName()).thenReturn("gemini");

        when(businessConfigService.getConfig(any())).thenReturn(BusinessConfigResponse.builder().businessName("Test Bistro").build());
        when(promptBuilder.buildSystemInstruction(any())).thenReturn("System instructions");
    }

    @Test
    @DisplayName("Router calls primary provider (Groq) on success")
    void testPrimaryProviderSuccess() {
        when(groqClient.chat(any(), any(), any(), any(), eq("Hello")))
                .thenReturn("Hello from Groq!");

        AiRouterService router = new AiRouterService(aiProperties, promptBuilder, businessConfigService, List.of(groqClient, geminiClient));
        String response = router.chat(tenantId, "sess-1", List.of(), "Hello");

        assertEquals("Hello from Groq!", response);
        verify(groqClient, times(1)).chat(any(), any(), any(), any(), eq("Hello"));
        verify(geminiClient, never()).chat(any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Router automatically triggers fallback provider (Gemini) when primary (Groq) fails")
    void testFallbackWhenPrimaryFails() {
        when(groqClient.chat(any(), any(), any(), any(), eq("Hello")))
                .thenThrow(new RuntimeException("Groq rate limit exceeded 429"));

        when(geminiClient.chat(any(), any(), any(), any(), eq("Hello")))
                .thenReturn("Hello from Gemini fallback!");

        AiRouterService router = new AiRouterService(aiProperties, promptBuilder, businessConfigService, List.of(groqClient, geminiClient));
        String response = router.chat(tenantId, "sess-1", List.of(), "Hello");

        assertEquals("Hello from Gemini fallback!", response);
        verify(groqClient, times(1)).chat(any(), any(), any(), any(), eq("Hello"));
        verify(geminiClient, times(1)).chat(any(), any(), any(), any(), eq("Hello"));
    }

    @Test
    @DisplayName("Router returns graceful handoff message if all providers fail")
    void testAllProvidersFailGracefully() {
        when(groqClient.chat(any(), any(), any(), any(), eq("Hello")))
                .thenThrow(new RuntimeException("Groq down"));
        when(geminiClient.chat(any(), any(), any(), any(), eq("Hello")))
                .thenThrow(new RuntimeException("Gemini down"));

        AiRouterService router = new AiRouterService(aiProperties, promptBuilder, businessConfigService, List.of(groqClient, geminiClient));
        String response = router.chat(tenantId, "sess-1", List.of(), "Hello");

        assertTrue(response.contains("[HANDOFF]"));
    }
}
