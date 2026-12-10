package com.ai.assistant.backend.request;

import jakarta.validation.constraints.NotBlank;

public record CustomerHandoffChoiceRequest(
        @NotBlank String choice,
        String callbackPhone,
        String customerName
) {}
