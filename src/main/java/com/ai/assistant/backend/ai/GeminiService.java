package com.ai.assistant.backend.ai;

import com.ai.assistant.backend.ai.dto.ChatMessage;
import com.ai.assistant.backend.ai.dto.GeminiRequest;
import com.ai.assistant.backend.service.BusinessConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Universal facade forwarding calls to AiRouterService or handling direct Gemini invocations.
 */
@Service
public class GeminiService {

    private final AiRouterService aiRouterService;

    @Autowired
    public GeminiService(AiRouterService aiRouterService) {
        this.aiRouterService = aiRouterService;
    }

    /**
     * Backward-compatible constructor for tests or components providing direct Gemini dependencies.
     */
    public GeminiService(GeminiProperties properties,
                         WebClient.Builder webClientBuilder,
                         ToolExecutor toolExecutor,
                         PromptBuilder promptBuilder,
                         BusinessConfigService businessConfigService) {
        AiProperties aiProps = new AiProperties();
        aiProps.setProvider("gemini");
        aiProps.getGemini().setApiKey(properties.getApiKey());
        aiProps.getGemini().setModel(properties.getModel());
        aiProps.getGemini().setBaseUrl(properties.getBaseUrl());

        GeminiClient geminiClient = new GeminiClient(aiProps, webClientBuilder, toolExecutor);
        this.aiRouterService = new AiRouterService(
                aiProps,
                promptBuilder,
                businessConfigService,
                List.of(geminiClient)
        );
    }

    public String chat(UUID tenantId,
                       String sessionToken,
                       List<GeminiRequest.Content> conversationHistory,
                       String newUserMessage) {
        List<ChatMessage> genericHistory = new ArrayList<>();
        if (conversationHistory != null) {
            for (GeminiRequest.Content content : conversationHistory) {
                String role = "model".equalsIgnoreCase(content.getRole()) ? "assistant" : "user";
                StringBuilder text = new StringBuilder();
                if (content.getParts() != null) {
                    for (GeminiRequest.Part p : content.getParts()) {
                        if (p.getText() != null) text.append(p.getText());
                    }
                }
                genericHistory.add(new ChatMessage(role, text.toString()));
            }
        }

        return aiRouterService.chat(tenantId, sessionToken, genericHistory, newUserMessage);
    }
}
