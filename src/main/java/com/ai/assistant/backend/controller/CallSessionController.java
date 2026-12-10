package com.ai.assistant.backend.controller;

import com.ai.assistant.backend.domain.entity.CallSession;
import com.ai.assistant.backend.response.CallSessionResponse;
import com.ai.assistant.backend.service.CallSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/calls")
@Tag(name = "Call Sessions", description = "Browser voice and phone call session management")
public class CallSessionController {

    private final CallSessionService callSessionService;

    public CallSessionController(CallSessionService callSessionService) {
        this.callSessionService = callSessionService;
    }

    @PostMapping("/session")
    @Operation(summary = "Initialize a new call session (for browser voice or phone)")
    public ResponseEntity<CallSessionResponse> createSession(@RequestBody(required = false) CreateSessionRequest request) {
        UUID tenantId = request != null ? request.tenantId() : null;
        String callerPhone = request != null ? request.callerPhone() : null;
        CallSession.ChannelType channel = request != null && request.channel() != null
                ? CallSession.ChannelType.valueOf(request.channel())
                : CallSession.ChannelType.BROWSER_VOICE;

        return ResponseEntity.ok(callSessionService.createSession(tenantId, callerPhone, channel));
    }

    @GetMapping
    @Operation(summary = "List recent call sessions")
    public ResponseEntity<List<CallSessionResponse>> getRecentSessions(@RequestParam(required = false) UUID tenantId) {
        return ResponseEntity.ok(callSessionService.getRecentSessions(tenantId));
    }

    public record CreateSessionRequest(
            UUID tenantId,
            String callerPhone,
            String channel
    ) {}
}