package com.ai.assistant.backend.ai;

import com.ai.assistant.backend.ai.dto.ChatMessage;
import com.ai.assistant.backend.service.BusinessConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Universal AI Router Service with automatic fallback support.
 *
 * Routes incoming turns to the primary provider (e.g. Groq for ultra-low latency).
 * If the primary provider encounters an error (rate limit, downtime, 503, invalid model),
 * it seamlessly switches to the fallback provider (e.g. Gemini) without failing the customer's call.
 */
@Service
public class AiRouterService {

    private static final Logger log = LoggerFactory.getLogger(AiRouterService.class);

    private final AiProperties aiProperties;
    private final PromptBuilder promptBuilder;
    private final BusinessConfigService businessConfigService;
    private final Map<String, AiClient> clients = new HashMap<>();

    public AiRouterService(AiProperties aiProperties,
                           PromptBuilder promptBuilder,
                           BusinessConfigService businessConfigService,
                           List<AiClient> aiClientList) {
        this.aiProperties = aiProperties;
        this.promptBuilder = promptBuilder;
        this.businessConfigService = businessConfigService;

        for (AiClient client : aiClientList) {
            this.clients.put(client.getProviderName().toLowerCase(), client);
        }
    }

    public String chat(UUID tenantId,
                       String sessionToken,
                       List<ChatMessage> conversationHistory,
                       String newUserMessage) {
        UUID effectiveTenant = tenantId != null ? tenantId : UUID.fromString("00000000-0000-0000-0000-000000000001");

        // 1. Build authoritative business instructions from tenant config
        String systemInstruction = promptBuilder.buildSystemInstruction(businessConfigService.getConfig(effectiveTenant));

        String primaryName = aiProperties.getProvider() != null ? aiProperties.getProvider().toLowerCase().trim() : "groq";
        String fallbackName = aiProperties.getFallbackProvider() != null ? aiProperties.getFallbackProvider().toLowerCase().trim() : "gemini";

        AiClient primary = clients.get(primaryName);
        AiClient fallback = clients.get(fallbackName);

        // 2. Attempt with primary provider
        if (primary != null) {
            try {
                log.info("Dispatching turn to primary AI provider: [{}]", primaryName);
                return primary.chat(effectiveTenant, sessionToken, systemInstruction, conversationHistory, newUserMessage);
            } catch (Exception primaryEx) {
                log.warn("Primary AI provider [{}] failed: {}. Triggering fallback...", primaryName, primaryEx.getMessage());
            }
        }

        // 3. Fallback provider if primary failed
        if (fallback != null && fallback != primary) {
            try {
                log.info("Dispatching turn to fallback AI provider: [{}]", fallbackName);
                return fallback.chat(effectiveTenant, sessionToken, systemInstruction, conversationHistory, newUserMessage);
            } catch (Exception fallbackEx) {
                log.error("Fallback AI provider [{}] also failed: {}", fallbackName, fallbackEx.getMessage());
            }
        }

        // 4. Graceful customer-facing response if all providers fail
        return "I apologize, but I am currently unable to process your request. Please hold while I connect you with a staff member. [HANDOFF]";
    }
}
