package com.ai.assistant.backend.controller;

import com.ai.assistant.backend.converter.HealthResponseConverter;
import com.ai.assistant.backend.response.HealthResponse;
import com.ai.assistant.backend.service.HealthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/health")
@Tag(name = "Health", description = "Service availability endpoints")
public class HealthController {

    private final HealthService healthService;
    private final HealthResponseConverter healthResponseConverter;

    public HealthController(HealthService healthService, HealthResponseConverter healthResponseConverter) {
        this.healthService = healthService;
        this.healthResponseConverter = healthResponseConverter;
    }

    @GetMapping
    @Operation(summary = "Check API availability")
    public ResponseEntity<HealthResponse> getHealth() {
        return ResponseEntity.ok(healthResponseConverter.toResponse(healthService.getHealth()));
    }
}
