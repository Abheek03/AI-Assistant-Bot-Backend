package com.ai.assistant.backend;

import io.github.cdimascio.dotenv.Dotenv;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Standalone live speed & integration test for Groq AI API.
 */
public class GroqLiveIntegrationTest {

    private static final Logger log = LoggerFactory.getLogger(GroqLiveIntegrationTest.class);

    private static String groqApiKey;
    private static String groqModel;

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

        for (String key : List.of("GROQ_API_KEY", "GROQ_KEY", "GROQ_APIKEY")) {
            String val = System.getProperty(key);
            if (val == null || val.isBlank()) {
                val = System.getenv(key);
            }
            if (val != null && !val.isBlank()) {
                groqApiKey = val.trim();
                break;
            }
        }

        groqModel = System.getProperty("GROQ_MODEL");
        if (groqModel == null || groqModel.isBlank()) {
            groqModel = System.getenv("GROQ_MODEL");
        }
        if (groqModel != null) {
            groqModel = groqModel.trim();
        }
    }

    @Test
    @DisplayName("Verify Groq API connection and test response speed")
    void testGroqApiSpeed() {
        assertNotNull(groqApiKey, "GROQ_API_KEY must be provided in .env or environment variables");
        assertFalse(groqApiKey.isBlank(), "GROQ_API_KEY must not be blank in .env");

        WebClient webClient = WebClient.builder()
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + groqApiKey)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();

        // Testing qwen/qwen3.8-27b or openai/gpt-oss-120b without max_tokens limit constraint
        String modelToUse = (groqModel != null && !groqModel.isBlank() && !groqModel.contains("llama3-8b"))
                ? groqModel
                : "qwen/qwen3.8-27b";

        log.info("Testing LIVE Groq API call with model: [{}]", modelToUse);

        Map<String, Object> requestBody = Map.of(
                "model", modelToUse,
                "messages", List.of(
                        Map.of("role", "system", "content", "You are a concise restaurant receptionist."),
                        Map.of("role", "user", "content", "Hello! What are your opening hours today?")
                ),
                "max_tokens", 300
        );

        long start = System.currentTimeMillis();
        Map<?, ?> response = null;
        try {
            response = webClient.post()
                    .uri("https://api.groq.com/openai/v1/chat/completions")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();
        } catch (WebClientResponseException e) {
            log.error("Groq API returned HTTP {}: {}", e.getStatusCode(), e.getResponseBodyAsString());
            fail("Groq API returned HTTP " + e.getStatusCode() + ": " + e.getResponseBodyAsString());
        }
        long elapsedMs = System.currentTimeMillis() - start;

        assertNotNull(response, "Response from Groq should not be null");
        log.info("Raw response from Groq: {}", response);

        // Parse content
        String answer = "";
        try {
            List<?> choices = (List<?>) response.get("choices");
            if (choices != null && !choices.isEmpty()) {
                Map<?, ?> firstChoice = (Map<?, ?>) choices.get(0);
                Map<?, ?> message = (Map<?, ?>) firstChoice.get("message");
                if (message != null) {
                    answer = (String) message.get("content");
                    if (answer == null || answer.isBlank()) {
                        // Reasoning models might output in reasoning_content
                        Object reasoning = message.get("reasoning_content");
                        if (reasoning != null) {
                            answer = reasoning.toString();
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("Failed to parse Groq response: {}", e.getMessage());
        }

        log.info("========================================");
        log.info("GROQ SPEED RESULT: {} ms ({} seconds)", elapsedMs, String.format("%.2f", elapsedMs / 1000.0));
        log.info("MODEL USED: {}", modelToUse);
        log.info("RESPONSE FROM GROQ:\n---> {}", answer);
        log.info("========================================");

        assertNotNull(answer);
        assertFalse(answer.isBlank(), "Expected non-empty response content from Groq");
    }
}
