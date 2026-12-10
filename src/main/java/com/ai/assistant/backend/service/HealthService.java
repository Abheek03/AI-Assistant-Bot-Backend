package com.ai.assistant.backend.service;

import com.ai.assistant.backend.domain.entity.HealthStatus;
import com.ai.assistant.backend.repository.HealthRepository;
import org.springframework.stereotype.Service;

@Service
public class HealthService {

    private final HealthRepository healthRepository;

    public HealthService(HealthRepository healthRepository) {
        this.healthRepository = healthRepository;
    }

    public HealthStatus getHealth() {
        return healthRepository.getCurrentStatus();
    }
}
