package com.ai.assistant.backend.service;

import com.ai.assistant.backend.converter.DtoConverter;
import com.ai.assistant.backend.domain.entity.BusinessConfig;
import com.ai.assistant.backend.repository.BusinessConfigRepository;
import com.ai.assistant.backend.response.BusinessConfigResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.util.UUID;

@Service
public class BusinessConfigService {

    public static final UUID DEFAULT_TENANT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private final BusinessConfigRepository businessConfigRepository;
    private final DtoConverter dtoConverter;

    public BusinessConfigService(BusinessConfigRepository businessConfigRepository, DtoConverter dtoConverter) {
        this.businessConfigRepository = businessConfigRepository;
        this.dtoConverter = dtoConverter;
    }

    @Transactional(readOnly = true)
    public BusinessConfigResponse getConfig(UUID tenantId) {
        UUID effectiveTenant = tenantId != null ? tenantId : DEFAULT_TENANT_ID;
        BusinessConfig config = businessConfigRepository.findByTenantId(effectiveTenant)
                .orElseGet(() -> BusinessConfig.builder()
                        .tenantId(effectiveTenant)
                        .businessName("Grand Bistro & Lounge")
                        .phoneNumber("+15551234567")
                        .timezone("America/New_York")
                        .openingTime(LocalTime.of(11, 0))
                        .closingTime(LocalTime.of(22, 0))
                        .slotIntervalMinutes(30)
                        .maxPartySize(12)
                        .maxDaysInAdvance(30)
                        .policiesAndFaq("Valet parking available. Smart casual dress code. Cancellation free up to 2 hours prior.")
                        .build());
        return dtoConverter.toBusinessConfigResponse(config);
    }
}
