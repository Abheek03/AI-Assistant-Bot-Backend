package com.ai.assistant.backend;

import com.ai.assistant.backend.ai.PromptBuilder;
import com.ai.assistant.backend.response.BusinessConfigResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PromptBuilderTest {

    private final PromptBuilder promptBuilder = new PromptBuilder();

    @Test
    @DisplayName("Builds prompt incorporating business_type, operating hours, and bookable services")
    void testBuildPromptWithMultiIndustryData() {
        BusinessConfigResponse config = BusinessConfigResponse.builder()
                .tenantId(UUID.randomUUID())
                .businessName("Apex Dental Care")
                .businessType("HEALTHCARE")
                .openingTime(LocalTime.of(8, 30))
                .closingTime(LocalTime.of(17, 30))
                .policiesAndFaq("24h cancellation notice required. We accept PPO insurance.")
                .bookableServices(List.of(
                        Map.of("id", "routine-exam", "name", "Routine Examination", "durationMinutes", 30),
                        Map.of("id", "deep-cleaning", "name", "Periodontal Deep Cleaning", "durationMinutes", 60)
                ))
                .build();

        String prompt = promptBuilder.buildSystemInstruction(config);

        assertNotNull(prompt);
        assertTrue(prompt.contains("Apex Dental Care"));
        assertTrue(prompt.contains("HEALTHCARE"));
        assertTrue(prompt.contains("08:30"));
        assertTrue(prompt.contains("17:30"));
        assertTrue(prompt.contains("Routine Examination"));
        assertTrue(prompt.contains("Periodontal Deep Cleaning"));
        assertTrue(prompt.contains("24h cancellation notice required"));
        assertTrue(prompt.contains("discover_services"));
        assertTrue(prompt.contains("check_availability"));
        assertTrue(prompt.contains("create_reservation"));
    }
}
