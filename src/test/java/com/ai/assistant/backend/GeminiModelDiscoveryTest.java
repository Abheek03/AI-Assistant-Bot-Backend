package com.ai.assistant.backend;

import io.github.cdimascio.dotenv.Dotenv;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.reactive.function.client.WebClient;

public class GeminiModelDiscoveryTest {

    private static final Logger log = LoggerFactory.getLogger(GeminiModelDiscoveryTest.class);
    private static String apiKey;

    @BeforeAll
    static void init() {
        try {
            Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();
            dotenv.entries().forEach(entry -> {
                if (System.getProperty(entry.getKey()) == null && System.getenv(entry.getKey()) == null) {
                    System.setProperty(entry.getKey(), entry.getValue());
                }
            });
        } catch (Exception ignored) {}

        apiKey = System.getProperty("GEMINI_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            apiKey = System.getenv("GEMINI_API_KEY");
        }
    }

    @Test
    @DisplayName("Query Google AI Studio for supported models")
    void listSupportedModels() {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("No GEMINI_API_KEY available.");
            return;
        }

        WebClient client = WebClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com/v1beta")
                .build();

        try {
            String modelsJson = client.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/models")
                            .queryParam("key", apiKey)
                            .build())
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            log.info("Available models from Google AI API:\n{}", modelsJson);
        } catch (Exception e) {
            log.error("Failed to query models: {}", e.getMessage(), e);
        }
    }
}
