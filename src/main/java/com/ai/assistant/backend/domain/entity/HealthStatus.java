package com.ai.assistant.backend.domain.entity;

import java.time.Instant;

public record HealthStatus(String status, Instant checkedAt) {
}
