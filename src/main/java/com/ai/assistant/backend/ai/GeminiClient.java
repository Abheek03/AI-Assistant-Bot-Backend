package com.ai.assistant.backend.ai;

import com.ai.assistant.backend.ai.dto.ChatMessage;
import com.ai.assistant.backend.ai.dto.GeminiRequest;
import com.ai.assistant.backend.ai.dto.GeminiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.*;

@Component
public class GeminiClient implements AiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

    private final AiProperties aiProperties;
    private final WebClient webClient;
    private final ToolExecutor toolExecutor;

    public GeminiClient(AiProperties aiProperties,
                        WebClient.Builder webClientBuilder,
                        ToolExecutor toolExecutor) {
        this.aiProperties = aiProperties;
        this.toolExecutor = toolExecutor;
        this.webClient = webClientBuilder
                .baseUrl(aiProperties.getGemini().getBaseUrl())
                .build();
    }

    @Override
    public String getProviderName() {
        return "gemini";
    }

    private String resolveApiKey() {
        if (aiProperties.getGemini().getApiKey() != null && !aiProperties.getGemini().getApiKey().isBlank()) {
            return aiProperties.getGemini().getApiKey().trim();
        }
        if (aiProperties.getApiKey() != null && !aiProperties.getApiKey().isBlank()) {
            return aiProperties.getApiKey().trim();
        }
        return null;
    }

    private String resolveModel() {
        if (aiProperties.getGemini().getModel() != null && !aiProperties.getGemini().getModel().isBlank()) {
            return aiProperties.getGemini().getModel().trim();
        }
        if (aiProperties.getModel() != null && !aiProperties.getModel().isBlank()) {
            return aiProperties.getModel().trim();
        }
        return "gemini-3.5-flash";
    }

    @Override
    public String chat(UUID tenantId,
                       String sessionToken,
                       String systemInstruction,
                       List<ChatMessage> conversationHistory,
                       String newUserMessage) {
        String apiKey = resolveApiKey();
        if (apiKey == null) {
            throw new IllegalStateException("Gemini API key not configured");
        }

        String model = resolveModel();

        GeminiRequest.SystemInstruction sysInstruction = GeminiRequest.SystemInstruction.builder()
                .parts(List.of(GeminiRequest.Part.builder().text(systemInstruction).build()))
                .build();

        List<GeminiRequest.Content> contents = new ArrayList<>();
        for (ChatMessage msg : conversationHistory) {
            String role = "assistant".equalsIgnoreCase(msg.role()) ? "model" : "user";
            contents.add(GeminiRequest.Content.builder()
                    .role(role)
                    .parts(List.of(GeminiRequest.Part.builder().text(msg.content()).build()))
                    .build());
        }

        contents.add(GeminiRequest.Content.builder()
                .role("user")
                .parts(List.of(GeminiRequest.Part.builder().text(newUserMessage).build()))
                .build());

        int maxToolIterations = 5;
        for (int i = 0; i < maxToolIterations; i++) {
            GeminiRequest request = GeminiRequest.builder()
                    .systemInstruction(sysInstruction)
                    .contents(contents)
                    .tools(List.of(GeminiRequest.Tool.builder()
                            .functionDeclarations(ToolDeclarations.ALL_TOOLS)
                            .build()))
                    .build();

            GeminiResponse response = callGeminiApi(apiKey, model, request);
            if (response == null || response.getCandidates() == null || response.getCandidates().isEmpty()) {
                throw new RuntimeException("Empty response from Gemini");
            }

            GeminiResponse.Candidate candidate = response.getCandidates().get(0);
            GeminiRequest.Content modelContent = candidate.getContent();

            if (modelContent == null || modelContent.getParts() == null || modelContent.getParts().isEmpty()) {
                throw new RuntimeException("Missing content in Gemini response");
            }

            contents.add(modelContent);

            List<GeminiRequest.Part> functionResponseParts = new ArrayList<>();
            for (GeminiRequest.Part part : modelContent.getParts()) {
                if (part.getFunctionCall() != null) {
                    GeminiRequest.FunctionCall call = part.getFunctionCall();
                    Map<String, Object> toolResult = toolExecutor.execute(
                            call.getName(),
                            call.getArgs() != null ? call.getArgs() : Map.of(),
                            tenantId,
                            sessionToken
                    );

                    functionResponseParts.add(GeminiRequest.Part.builder()
                            .functionResponse(GeminiRequest.FunctionResponse.builder()
                                    .name(call.getName())
                                    .response(toolResult)
                                    .build())
                            .build());
                }
            }

            if (functionResponseParts.isEmpty()) {
                for (GeminiRequest.Part part : modelContent.getParts()) {
                    if (part.getText() != null && !part.getText().isBlank()) {
                        return part.getText();
                    }
                }
                return "Thank you for contacting us. How else may I assist you today?";
            }

            contents.add(GeminiRequest.Content.builder()
                    .role("user")
                    .parts(functionResponseParts)
                    .build());
        }

        return "Your request has been processed. Is there anything else I can help you with?";
    }

    private GeminiResponse callGeminiApi(String apiKey, String model, GeminiRequest request) {
        int maxAttempts = 2;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return webClient.post()
                        .uri(uriBuilder -> uriBuilder
                                .path("/models/" + model + ":generateContent")
                                .queryParam("key", apiKey)
                                .build())
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(request)
                        .retrieve()
                        .bodyToMono(GeminiResponse.class)
                        .block();
            } catch (WebClientResponseException e) {
                int status = e.getStatusCode().value();
                log.warn("Gemini API call attempt {}/{} returned HTTP {}: {}", attempt, maxAttempts, status, e.getResponseBodyAsString());
                if ((status == 503 || status == 429) && attempt < maxAttempts) {
                    try { Thread.sleep(1000L); } catch (InterruptedException ignored) {}
                    continue;
                }
                throw e;
            } catch (Exception e) {
                log.warn("Gemini API call failed: {}", e.getMessage());
                throw e;
            }
        }
        return null;
    }
}
