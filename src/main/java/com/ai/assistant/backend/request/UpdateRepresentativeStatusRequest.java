package com.ai.assistant.backend.request;

import jakarta.validation.constraints.NotBlank;

public record UpdateRepresentativeStatusRequest(
        @NotBlank String status
) {}
