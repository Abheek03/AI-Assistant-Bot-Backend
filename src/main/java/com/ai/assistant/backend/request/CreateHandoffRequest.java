package com.ai.assistant.backend.request;

import jakarta.validation.constraints.NotBlank;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record CreateHandoffRequest(
        UUID tenantId,
        @NotBlank String sessionToken,
        @NotBlank String reason,
        String customerName,
        String customerPhone,
        String customerOriginalRequest,
        Map<String, Object> reservationDetails,
        List<String> actionsAttempted,
        List<String> unresolvedQuestions,
        String aiSummary
) {}
