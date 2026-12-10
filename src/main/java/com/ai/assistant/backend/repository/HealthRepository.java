package com.ai.assistant.backend.repository;

import com.ai.assistant.backend.domain.entity.HealthStatus;
import org.springframework.stereotype.Repository;

import java.time.Instant;

@Repository
public class HealthRepository {

    public HealthStatus getCurrentStatus() {
        return new HealthStatus("UP", Instant.now());
    }
}
