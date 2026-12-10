package com.ai.assistant.backend.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Current API availability")
public record HealthResponse(
        @Schema(example = "UP") String status,
        @Schema(example = "2026-09-24T07:49:09Z") Instant checkedAt) {
}
