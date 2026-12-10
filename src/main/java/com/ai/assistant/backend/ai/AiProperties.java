package com.ai.assistant.backend.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "ai")
public class AiProperties {

    /**
     * Primary provider: "groq", "gemini", or "openai"
     */
    private String provider = "groq";

    /**
     * Fallback provider to use if primary provider fails: "gemini", "groq", or "none"
     */
    private String fallbackProvider = "gemini";

    /**
     * Universal API key (used if provider-specific key is not set)
     */
    private String apiKey;

    /**
     * Universal default model
     */
    private String model;

    // --- Provider-specific configurations ---
    private final ProviderConfig groq = new ProviderConfig(
            "https://api.groq.com/openai/v1",
            "qwen/qwen3.8-27b"
    );

    private final ProviderConfig gemini = new ProviderConfig(
            "https://generativelanguage.googleapis.com/v1beta",
            "gemini-3.5-flash"
    );

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public String getFallbackProvider() { return fallbackProvider; }
    public void setFallbackProvider(String fallbackProvider) { this.fallbackProvider = fallbackProvider; }

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public ProviderConfig getGroq() { return groq; }
    public ProviderConfig getGemini() { return gemini; }

    public static class ProviderConfig {
        private String apiKey;
        private String baseUrl;
        private String model;

        public ProviderConfig() {}

        public ProviderConfig(String baseUrl, String defaultModel) {
            this.baseUrl = baseUrl;
            this.model = defaultModel;
        }

        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }

        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }

        public String getModel() { return model; }
        public void setModel(String model) { this.model = model; }
    }
}
