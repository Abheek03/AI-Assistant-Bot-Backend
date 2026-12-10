package com.ai.assistant.backend.controller;

import com.ai.assistant.backend.ai.GeminiService;
import com.ai.assistant.backend.ai.SessionManager;
import com.ai.assistant.backend.ai.dto.GeminiRequest;
import com.ai.assistant.backend.service.CallSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ai")
@Tag(name = "AI Voice & Chat", description = "Receptionist interaction endpoints for browser voice and chat clients")
public class AiVoiceController {

    private static final Logger log = LoggerFactory.getLogger(AiVoiceController.class);

    private final GeminiService geminiService;
    private final SessionManager sessionManager;
    private final CallSessionService callSessionService;
    private final SimpMessagingTemplate messagingTemplate;
    private final com.ai.assistant.backend.service.HandoffService handoffService;

    public AiVoiceController(GeminiService geminiService,
                              SessionManager sessionManager,
                              CallSessionService callSessionService,
                              SimpMessagingTemplate messagingTemplate,
                              com.ai.assistant.backend.service.HandoffService handoffService) {
        this.geminiService = geminiService;
        this.sessionManager = sessionManager;
        this.callSessionService = callSessionService;
        this.messagingTemplate = messagingTemplate;
        this.handoffService = handoffService;
    }

    @PostMapping("/chat")
    @Operation(summary = "Send a text or transcribed voice turn to Gemini and execute tools")
    public ResponseEntity<AiChatResponse> chat(@RequestBody AiChatRequest request) {
        String sessionToken = request.sessionToken() != null ? request.sessionToken() : "web-default";
        List<GeminiRequest.Content> history = sessionManager.getHistory(sessionToken);

        // Record incoming user message to call session
        callSessionService.appendTranscriptMessage(sessionToken, "user", request.message());

        String aiResponse = geminiService.chat(request.tenantId(), sessionToken, history, request.message());

        // Record assistant response
        callSessionService.appendTranscriptMessage(sessionToken, "assistant", aiResponse);

        boolean isHandoff = aiResponse.contains("[HANDOFF]");
        if (isHandoff && handoffService != null) {
            try {
                handoffService.createHandoff(new com.ai.assistant.backend.request.CreateHandoffRequest(
                        request.tenantId(),
                        sessionToken,
                        "AI marked turn for handoff: [HANDOFF]",
                        null,
                        null,
                        request.message(),
                        null,
                        List.of("AI responded with handoff marker"),
                        List.of(),
                        null
                ));
            } catch (Exception ex) {
                log.warn("Could not register handoff for session {}: {}", sessionToken, ex.getMessage());
            }
        }

        return ResponseEntity.ok(new AiChatResponse(sessionToken, aiResponse, isHandoff));
    }

    /**
     * WebSocket STOMP endpoint for browser voice client.
     * Clients send messages to /app/voice.speak and receive replies on /topic/voice.{sessionToken}
     */
    @MessageMapping("/voice.speak")
    public void handleBrowserVoiceMessage(AiChatRequest message) {
        String sessionToken = message.sessionToken() != null ? message.sessionToken() : "ws-default";
        List<GeminiRequest.Content> history = sessionManager.getHistory(sessionToken);

        callSessionService.appendTranscriptMessage(sessionToken, "user", message.message());
        String aiResponse = geminiService.chat(message.tenantId(), sessionToken, history, message.message());
        callSessionService.appendTranscriptMessage(sessionToken, "assistant", aiResponse);

        boolean isHandoff = aiResponse.contains("[HANDOFF]");
        if (isHandoff && handoffService != null) {
            try {
                handoffService.createHandoff(new com.ai.assistant.backend.request.CreateHandoffRequest(
                        message.tenantId(),
                        sessionToken,
                        "AI marked turn for handoff: [HANDOFF]",
                        null,
                        null,
                        message.message(),
                        null,
                        List.of("AI responded with handoff marker via STOMP"),
                        List.of(),
                        null
                ));
            } catch (Exception ex) {
                log.warn("Could not register handoff for STOMP session {}: {}", sessionToken, ex.getMessage());
            }
        }

        var response = new AiChatResponse(sessionToken, aiResponse, isHandoff);

        // Send back to the caller's specific topic
        messagingTemplate.convertAndSend("/topic/voice." + sessionToken, response);
    }

    public record AiChatRequest(
            UUID tenantId,
            String sessionToken,
            @NotBlank String message
    ) {}

    public record AiChatResponse(
            String sessionToken,
            String reply,
            boolean handoffRequired
    ) {}
}
