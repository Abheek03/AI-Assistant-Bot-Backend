package com.ai.assistant.backend.controller;

import com.ai.assistant.backend.request.CheckAvailabilityRequest;
import com.ai.assistant.backend.response.AvailabilityResponse;
import com.ai.assistant.backend.service.AvailabilityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/availability")
@Tag(name = "Availability", description = "Authoritative slot availability and alternative-time suggestions")
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    public AvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @GetMapping
    @Operation(summary = "Check availability for date and party size")
    public ResponseEntity<AvailabilityResponse> checkAvailability(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime time,
            @RequestParam(defaultValue = "2") int partySize) {

        var req = new CheckAvailabilityRequest(tenantId, date, time, partySize);
        return ResponseEntity.ok(availabilityService.checkAvailability(req));
    }

    @PostMapping("/check")
    @Operation(summary = "Check availability (POST payload)")
    public ResponseEntity<AvailabilityResponse> checkAvailabilityPost(
            @Valid @RequestBody CheckAvailabilityRequest request) {
        return ResponseEntity.ok(availabilityService.checkAvailability(request));
    }
}
