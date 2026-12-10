package com.ai.assistant.backend.ai.dto;

public record ChatMessage(
        String role,    // "system", "user", "assistant"
        String content
) {
    public static ChatMessage system(String text) {
        return new ChatMessage("system", text);
    }

    public static ChatMessage user(String text) {
        return new ChatMessage("user", text);
    }

    public static ChatMessage assistant(String text) {
        return new ChatMessage("assistant", text);
    }
}
