package com.ai.assistant.backend;

import com.ai.assistant.backend.ai.GeminiProperties;
import com.ai.assistant.backend.ai.GeminiService;
import com.ai.assistant.backend.ai.PromptBuilder;
import com.ai.assistant.backend.ai.ToolExecutor;
import com.ai.assistant.backend.config.WebClientConfig;
import com.ai.assistant.backend.response.BusinessConfigResponse;
import com.ai.assistant.backend.service.BusinessConfigService;
import io.github.cdimascio.dotenv.Dotenv;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Live Integration Test for Google Gemini AI.
 * Makes real HTTP calls to the Google Generative Language API using credentials from .env.
 */
@ExtendWith(MockitoExtension.class)
public class GeminiLiveIntegrationTest {

    private static final Logger log = LoggerFactory.getLogger(GeminiLiveIntegrationTest.class);

    @Mock
    private ToolExecutor toolExecutor;

    @Mock
    private BusinessConfigService businessConfigService;

    private static String liveApiKey;
    private static String configuredModel;

    @BeforeAll
    static void loadEnvSecrets() {
        try {
            Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();
            dotenv.entries().forEach(entry -> {
                if (System.getProperty(entry.getKey()) == null && System.getenv(entry.getKey()) == null) {
                    System.setProperty(entry.getKey(), entry.getValue());
                }
            });
        } catch (Exception ignored) {
        }

        liveApiKey = System.getProperty("GEMINI_API_KEY");
        if (liveApiKey == null || liveApiKey.isBlank()) {
            liveApiKey = System.getenv("GEMINI_API_KEY");
        }

        configuredModel = System.getProperty("GEMINI_MODEL");
        if (configuredModel == null || configuredModel.isBlank()) {
            configuredModel = System.getenv("GEMINI_MODEL");
        }
    }

    @Test
    @DisplayName("Verify real connection with Google Gemini AI API")
    void testRealGeminiApiCall() {
        assertNotNull(liveApiKey, "GEMINI_API_KEY must be provided in .env or environment variables");
        assertFalse(liveApiKey.isBlank(), "GEMINI_API_KEY must not be blank in .env");

        WebClient.Builder webClientBuilder = new WebClientConfig().webClientBuilder();

        // Models supported by your key according to Google's model list, in order of preference
        List<String> candidateModels = List.of(
                "gemini-3.5-flash",
                "gemini-3.5-flash-lite",
                "gemini-3.6-flash",
                "gemini-3.7-flash",
                "gemini-3.8-flash"
        );

        PromptBuilder promptBuilder = new PromptBuilder();
        when(businessConfigService.getConfig(any(UUID.class)))
                .thenReturn(BusinessConfigResponse.builder()
                        .businessName("Grand Bistro & Lounge")
                        .openingTime(LocalTime.of(11, 0))
                        .closingTime(LocalTime.of(22, 0))
                        .policiesAndFaq("Dress code is smart casual. Valet parking available.")
                        .build());

        UUID tenantId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        String userMessage = "Hello! What restaurant is this and what are your opening hours?";

        String successfulResponse = null;
        long responseTime = 0;
        String successfulModel = null;

        for (String modelName : candidateModels) {
            log.info("Attempting live generateContent with model: [{}]", modelName);

            GeminiProperties properties = new GeminiProperties();
            properties.setApiKey(liveApiKey);
            properties.setModel(modelName);
            properties.setBaseUrl("https://generativelanguage.googleapis.com/v1beta");

            GeminiService geminiService = new GeminiService(
                    properties,
                    webClientBuilder,
                    toolExecutor,
                    promptBuilder,
                    businessConfigService
            );

            long start = System.currentTimeMillis();
            String aiResponse = geminiService.chat(tenantId, "live-test-session", List.of(), userMessage);
            long elapsed = System.currentTimeMillis() - start;

            if (aiResponse != null && !aiResponse.contains("I apologize, but I am unable to process your request")) {
                successfulResponse = aiResponse;
                responseTime = elapsed;
                successfulModel = modelName;
                break;
            } else {
                log.warn("Model [{}] did not produce a valid reply (took {} ms), trying next candidate...", modelName, elapsed);
            }
        }

        log.info("Live Gemini test result with model [{}]: took {} ms\n---> {}", successfulModel, responseTime, successfulResponse);

        assertNotNull(successfulResponse, "Expected at least one model to produce a valid response");
        assertFalse(successfulResponse.isBlank());
    }
}
