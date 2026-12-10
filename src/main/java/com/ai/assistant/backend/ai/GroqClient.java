package com.ai.assistant.backend.ai;

import com.ai.assistant.backend.ai.dto.ChatMessage;
import tools.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.*;

@Component
public class GroqClient implements AiClient {

    private static final Logger log = LoggerFactory.getLogger(GroqClient.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    private final AiProperties aiProperties;
    private final WebClient webClient;
    private final ToolExecutor toolExecutor;

    public GroqClient(AiProperties aiProperties,
                      WebClient.Builder webClientBuilder,
                      ToolExecutor toolExecutor) {
        this.aiProperties = aiProperties;
        this.toolExecutor = toolExecutor;
        this.webClient = webClientBuilder
                .baseUrl(aiProperties.getGroq().getBaseUrl())
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    @Override
    public String getProviderName() {
        return "groq";
    }

    private String resolveApiKey() {
        if (aiProperties.getGroq().getApiKey() != null && !aiProperties.getGroq().getApiKey().isBlank()) {
            return aiProperties.getGroq().getApiKey().trim();
        }
        if (aiProperties.getApiKey() != null && !aiProperties.getApiKey().isBlank()) {
            return aiProperties.getApiKey().trim();
        }
        return null;
    }

    private String resolveModel() {
        if (aiProperties.getGroq().getModel() != null && !aiProperties.getGroq().getModel().isBlank()) {
            return aiProperties.getGroq().getModel().trim();
        }
        if (aiProperties.getModel() != null && !aiProperties.getModel().isBlank()) {
            return aiProperties.getModel().trim();
        }
        return "qwen/qwen3.8-27b";
    }

    @Override
    public String chat(UUID tenantId,
                       String sessionToken,
                       String systemInstruction,
                       List<ChatMessage> conversationHistory,
                       String newUserMessage) {
        String apiKey = resolveApiKey();
        if (apiKey == null) {
            throw new IllegalStateException("Groq API key not configured");
        }

        String model = resolveModel();

        // Build messages payload
        List<Map<String, Object>> messages = new ArrayList<>();
        if (systemInstruction != null && !systemInstruction.isBlank()) {
            messages.add(Map.of("role", "system", "content", systemInstruction));
        }

        for (ChatMessage msg : conversationHistory) {
            messages.add(Map.of("role", msg.role(), "content", msg.content()));
        }
        messages.add(Map.of("role", "user", "content", newUserMessage));

        // Multi-turn tool execution loop
        int maxToolIterations = 5;
        for (int i = 0; i < maxToolIterations; i++) {
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model);
            requestBody.put("messages", messages);
            requestBody.put("tools", ToolDeclarations.OPENAI_TOOLS);
            requestBody.put("tool_choice", "auto");
            requestBody.put("temperature", 0.7);
            requestBody.put("max_tokens", 350);

            Map<?, ?> response = callGroqApi(apiKey, requestBody);
            if (response == null || !response.containsKey("choices")) {
                throw new RuntimeException("Empty or invalid response from Groq");
            }

            List<?> choices = (List<?>) response.get("choices");
            if (choices == null || choices.isEmpty()) {
                throw new RuntimeException("No choices returned by Groq");
            }

            Map<?, ?> firstChoice = (Map<?, ?>) choices.get(0);
            Map<?, ?> messageObj = (Map<?, ?>) firstChoice.get("message");
            if (messageObj == null) {
                throw new RuntimeException("No message object returned by Groq");
            }

            // Check for tool calls
            Object toolCallsObj = messageObj.get("tool_calls");
            if (toolCallsObj instanceof List<?> toolCalls && !toolCalls.isEmpty()) {
                // Append assistant message with tool calls
                messages.add(new HashMap<String, Object>((Map<String, Object>) messageObj));

                for (Object tcObj : toolCalls) {
                    if (tcObj instanceof Map<?, ?> tc) {
                        String toolCallId = (String) tc.get("id");
                        Map<?, ?> function = (Map<?, ?>) tc.get("function");
                        String functionName = (String) function.get("name");
                        String argsJson = (String) function.get("arguments");

                        Map<String, Object> args = parseJsonMap(argsJson);
                        Map<String, Object> toolResult = toolExecutor.execute(functionName, args, tenantId, sessionToken);

                        String resultJson;
                        try {
                            resultJson = objectMapper.writeValueAsString(toolResult);
                        } catch (Exception e) {
                            resultJson = toolResult.toString();
                        }

                        Map<String, Object> toolMsg = new HashMap<>();
                        toolMsg.put("role", "tool");
                        toolMsg.put("tool_call_id", toolCallId);
                        toolMsg.put("name", functionName);
                        toolMsg.put("content", resultJson);
                        messages.add(toolMsg);
                    }
                }
                continue; // Next iteration to let model inspect tool output
            }

            // Text output reached
            Object content = messageObj.get("content");
            if (content != null && !content.toString().isBlank()) {
                return content.toString();
            }

            Object reasoning = messageObj.get("reasoning_content");
            if (reasoning != null && !reasoning.toString().isBlank()) {
                return reasoning.toString();
            }
        }

        return "Your request has been processed. Is there anything else I can assist you with?";
    }

    private Map<?, ?> callGroqApi(String apiKey, Map<String, Object> requestBody) {
        int maxAttempts = 2;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return webClient.post()
                        .uri("/chat/completions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                        .bodyValue(requestBody)
                        .retrieve()
                        .bodyToMono(Map.class)
                        .block();
            } catch (WebClientResponseException e) {
                log.warn("Groq API returned HTTP {} (attempt {}/{}): {}",
                        e.getStatusCode(), attempt, maxAttempts, e.getResponseBodyAsString());
                if ((e.getStatusCode().value() == 429 || e.getStatusCode().value() == 503) && attempt < maxAttempts) {
                    try { Thread.sleep(1000L); } catch (InterruptedException ignored) {}
                    continue;
                }
                throw e;
            } catch (Exception e) {
                log.warn("Groq API network call failed: {}", e.getMessage());
                throw e;
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseJsonMap(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(json, Map.class);
        } catch (Exception e) {
            log.warn("Could not parse arguments JSON: {}", json);
            return Map.of();
        }
    }
}
