package com.ai.assistant.backend.ai;

import com.ai.assistant.backend.ai.dto.ChatMessage;

import java.util.List;
import java.util.UUID;

/**
 * Universal interface implemented by all LLM providers (Groq, Gemini, OpenAI, etc.).
 */
public interface AiClient {

    /**
     * Unique provider identifier (e.g., "groq", "gemini").
     */
    String getProviderName();

    /**
     * Executes a chat turn with support for function/tool calling.
     *
     * @param tenantId            the tenant identifier
     * @param sessionToken        active session identifier
     * @param systemInstruction   the system prompt describing business policies & rules
     * @param conversationHistory previous conversation messages
     * @param newUserMessage      the incoming message from the user
     * @return the assistant response
     */
    String chat(UUID tenantId,
                String sessionToken,
                String systemInstruction,
                List<ChatMessage> conversationHistory,
                String newUserMessage);
}
