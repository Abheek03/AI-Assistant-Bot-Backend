package com.ai.assistant.backend.converter;

import com.ai.assistant.backend.domain.entity.HealthStatus;
import com.ai.assistant.backend.response.HealthResponse;
import org.springframework.stereotype.Component;

@Component
public class HealthResponseConverter {

    public HealthResponse toResponse(HealthStatus healthStatus) {
        return new HealthResponse(healthStatus.status(), healthStatus.checkedAt());
    }
}
