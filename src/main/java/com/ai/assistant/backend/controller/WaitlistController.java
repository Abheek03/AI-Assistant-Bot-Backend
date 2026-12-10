package com.ai.assistant.backend.controller;

import com.ai.assistant.backend.domain.entity.Waitlist;
import com.ai.assistant.backend.request.AddToWaitlistRequest;
import com.ai.assistant.backend.response.WaitlistResponse;
import com.ai.assistant.backend.service.WaitlistService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/waitlist")
@Tag(name = "Waitlist", description = "Waitlist management endpoints")
public class WaitlistController {

    private final WaitlistService waitlistService;

    public WaitlistController(WaitlistService waitlistService) {
        this.waitlistService = waitlistService;
    }

    @PostMapping
    @Operation(summary = "Add a guest to the waitlist")
    public ResponseEntity<WaitlistResponse> addToWaitlist(@Valid @RequestBody AddToWaitlistRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(waitlistService.addToWaitlist(request));
    }

    @GetMapping
    @Operation(summary = "List waitlist entries, optionally filtered by date")
    public ResponseEntity<List<WaitlistResponse>> getWaitlist(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        if (date != null) {
            return ResponseEntity.ok(waitlistService.getWaitlistByDate(tenantId, date));
        }
        return ResponseEntity.ok(waitlistService.getActiveWaitlist(tenantId));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update status of a waitlist entry")
    public ResponseEntity<WaitlistResponse> updateStatus(
            @PathVariable UUID id,
            @RequestParam(required = false) UUID tenantId,
            @RequestParam Waitlist.WaitlistStatus status) {
        return ResponseEntity.ok(waitlistService.updateWaitlistStatus(tenantId, id, status));
    }
}
