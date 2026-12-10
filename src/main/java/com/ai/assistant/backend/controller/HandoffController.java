package com.ai.assistant.backend.controller;

import com.ai.assistant.backend.domain.entity.HandoffRequest.CustomerChoice;
import com.ai.assistant.backend.domain.entity.HandoffRequest.HandoffStatus;
import com.ai.assistant.backend.domain.entity.Representative.RepresentativeStatus;
import com.ai.assistant.backend.request.CompleteHandoffRequest;
import com.ai.assistant.backend.request.CreateHandoffRequest;
import com.ai.assistant.backend.request.CustomerHandoffChoiceRequest;
import com.ai.assistant.backend.request.UpdateRepresentativeStatusRequest;
import com.ai.assistant.backend.response.HandoffResponse;
import com.ai.assistant.backend.response.RepresentativeResponse;
import com.ai.assistant.backend.service.HandoffService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/handoffs")
@Tag(name = "AI-to-Human Handoff", description = "Endpoints for customer handoff choices, representative queue, and handoff lifecycle")
public class HandoffController {

    private final HandoffService handoffService;

    public HandoffController(HandoffService handoffService) {
        this.handoffService = handoffService;
    }

    @PostMapping
    @Operation(summary = "Create or initialize an AI-to-human handoff request")
    public ResponseEntity<HandoffResponse> createHandoff(@Valid @RequestBody CreateHandoffRequest request) {
        return ResponseEntity.ok(handoffService.createHandoff(request));
    }

    @GetMapping("/queue")
    @Operation(summary = "View representative incoming handoff queue")
    public ResponseEntity<List<HandoffResponse>> getQueue(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) HandoffStatus status,
            @RequestParam(required = false) CustomerChoice choice) {
        return ResponseEntity.ok(handoffService.getQueue(tenantId, status, choice));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Retrieve complete handoff details, transcript, and AI summary by ID")
    public ResponseEntity<HandoffResponse> getHandoffById(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID tenantId) {
        return ResponseEntity.ok(handoffService.getHandoffById(tenantId, id));
    }

    @GetMapping("/session/{sessionToken}")
    @Operation(summary = "Retrieve handoff status and waiting time estimate for a conversation session")
    public ResponseEntity<HandoffResponse> getHandoffBySessionToken(@PathVariable String sessionToken) {
        return ResponseEntity.ok(handoffService.getHandoffBySessionToken(sessionToken));
    }

    @PostMapping("/session/{sessionToken}/choice")
    @Operation(summary = "Submit customer choice: Wait, Request Callback, or Cancel")
    public ResponseEntity<HandoffResponse> submitCustomerChoice(
            @PathVariable String sessionToken,
            @Valid @RequestBody CustomerHandoffChoiceRequest request) {
        String choice = request.choice().toUpperCase().trim();
        return switch (choice) {
            case "WAITING", "WAIT" -> ResponseEntity.ok(handoffService.chooseToWait(sessionToken));
            case "CALLBACK_REQUESTED", "CALLBACK" -> ResponseEntity.ok(handoffService.requestCallback(sessionToken, request));
            case "CANCELLED", "CANCEL" -> ResponseEntity.ok(handoffService.cancelHandoff(sessionToken));
            default -> throw new IllegalArgumentException("Unknown choice: " + request.choice() + ". Valid options: WAITING, CALLBACK_REQUESTED, CANCELLED");
        };
    }

    @PostMapping("/{id}/accept")
    @Operation(summary = "Representative accepts an incoming handoff request")
    public ResponseEntity<HandoffResponse> acceptHandoff(
            @PathVariable UUID id,
            @RequestParam UUID representativeId,
            @RequestParam(required = false) UUID tenantId) {
        return ResponseEntity.ok(handoffService.acceptHandoff(tenantId, id, representativeId));
    }

    @PostMapping("/{id}/complete")
    @Operation(summary = "Representative marks handoff as completed with internal notes")
    public ResponseEntity<HandoffResponse> completeHandoff(
            @PathVariable UUID id,
            @RequestBody(required = false) CompleteHandoffRequest request,
            @RequestParam(required = false) UUID tenantId) {
        return ResponseEntity.ok(handoffService.completeHandoff(tenantId, id, request));
    }

    // --- Representative Management ---

    @GetMapping("/representatives")
    @Operation(summary = "List representatives and their current availability and workload")
    public ResponseEntity<List<RepresentativeResponse>> getRepresentatives(@RequestParam(required = false) UUID tenantId) {
        return ResponseEntity.ok(handoffService.getRepresentatives(tenantId));
    }

    @PutMapping("/representatives/{id}/status")
    @Operation(summary = "Update representative status (AVAILABLE, BUSY, OFFLINE)")
    public ResponseEntity<RepresentativeResponse> updateRepresentativeStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRepresentativeStatusRequest request,
            @RequestParam(required = false) UUID tenantId) {
        RepresentativeStatus status = RepresentativeStatus.valueOf(request.status().toUpperCase().trim());
        return ResponseEntity.ok(handoffService.updateRepresentativeStatus(tenantId, id, status));
    }
}
