package com.ai.assistant.backend.service;

import com.ai.assistant.backend.converter.DtoConverter;
import com.ai.assistant.backend.domain.entity.Waitlist;
import com.ai.assistant.backend.repository.WaitlistRepository;
import com.ai.assistant.backend.request.AddToWaitlistRequest;
import com.ai.assistant.backend.response.WaitlistResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class WaitlistService {

    private static final Logger log = LoggerFactory.getLogger(WaitlistService.class);
    public static final UUID DEFAULT_TENANT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private final WaitlistRepository waitlistRepository;
    private final DashboardNotifier dashboardNotifier;
    private final DtoConverter dtoConverter;

    public WaitlistService(WaitlistRepository waitlistRepository,
                           DashboardNotifier dashboardNotifier,
                           DtoConverter dtoConverter) {
        this.waitlistRepository = waitlistRepository;
        this.dashboardNotifier = dashboardNotifier;
        this.dtoConverter = dtoConverter;
    }

    @Transactional
    public WaitlistResponse addToWaitlist(AddToWaitlistRequest request) {
        UUID tenantId = request.tenantId() != null ? request.tenantId() : DEFAULT_TENANT_ID;

        Waitlist entry = Waitlist.builder()
                .tenantId(tenantId)
                .customerName(request.customerName().trim())
                .customerPhone(request.customerPhone().trim())
                .customerEmail(request.customerEmail() != null ? request.customerEmail().trim() : null)
                .requestedDate(request.requestedDate())
                .requestedTime(request.requestedTime())
                .partySize(request.partySize())
                .status(Waitlist.WaitlistStatus.WAITING)
                .notes(request.notes())
                .build();

        Waitlist saved = waitlistRepository.save(entry);
        WaitlistResponse response = dtoConverter.toWaitlistResponse(saved);

        dashboardNotifier.notifyWaitlistUpdated(response);
        return response;
    }

    @Transactional(readOnly = true)
    public List<WaitlistResponse> getWaitlistByDate(UUID tenantId, LocalDate date) {
        UUID effectiveTenant = tenantId != null ? tenantId : DEFAULT_TENANT_ID;
        return waitlistRepository.findByTenantIdAndRequestedDateAndStatusOrderByCreatedAtAsc(
                effectiveTenant,
                date,
                Waitlist.WaitlistStatus.WAITING
        ).stream().map(dtoConverter::toWaitlistResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<WaitlistResponse> getActiveWaitlist(UUID tenantId) {
        UUID effectiveTenant = tenantId != null ? tenantId : DEFAULT_TENANT_ID;
        return waitlistRepository.findByTenantIdAndStatusOrderByRequestedDateAscRequestedTimeAsc(
                effectiveTenant,
                Waitlist.WaitlistStatus.WAITING
        ).stream().map(dtoConverter::toWaitlistResponse).toList();
    }

    @Transactional
    public WaitlistResponse updateWaitlistStatus(UUID tenantId, UUID waitlistId, Waitlist.WaitlistStatus status) {
        Waitlist entry = waitlistRepository.findById(waitlistId)
                .orElseThrow(() -> new IllegalArgumentException("Waitlist entry not found with id: " + waitlistId));

        entry.setStatus(status);
        Waitlist updated = waitlistRepository.save(entry);
        WaitlistResponse response = dtoConverter.toWaitlistResponse(updated);

        dashboardNotifier.notifyWaitlistUpdated(response);
        return response;
    }
}
