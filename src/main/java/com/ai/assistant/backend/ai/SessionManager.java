package com.ai.assistant.backend.ai;

import com.ai.assistant.backend.ai.dto.GeminiRequest;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SessionManager {

    // In-memory conversation history cache for active voice/chat sessions
    private final Map<String, List<GeminiRequest.Content>> sessionHistories = new ConcurrentHashMap<>();

    public List<GeminiRequest.Content> getHistory(String sessionToken) {
        return sessionHistories.computeIfAbsent(sessionToken, k -> new ArrayList<>());
    }

    public void updateHistory(String sessionToken, List<GeminiRequest.Content> history) {
        sessionHistories.put(sessionToken, history);
    }

    public void clearSession(String sessionToken) {
        sessionHistories.remove(sessionToken);
    }
}
