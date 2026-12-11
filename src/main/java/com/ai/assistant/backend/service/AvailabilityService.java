package com.ai.assistant.backend.service;

import com.ai.assistant.backend.domain.entity.AvailabilitySlot;
import com.ai.assistant.backend.domain.entity.BusinessConfig;
import com.ai.assistant.backend.repository.AvailabilitySlotRepository;
import com.ai.assistant.backend.repository.BusinessConfigRepository;
import com.ai.assistant.backend.request.CheckAvailabilityRequest;
import com.ai.assistant.backend.response.AvailabilityResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class AvailabilityService {

    private static final Logger log = LoggerFactory.getLogger(AvailabilityService.class);
    public static final UUID DEFAULT_TENANT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private final AvailabilitySlotRepository slotRepository;
    private final BusinessConfigRepository businessConfigRepository;

    public AvailabilityService(AvailabilitySlotRepository slotRepository,
                               BusinessConfigRepository businessConfigRepository) {
        this.slotRepository = slotRepository;
        this.businessConfigRepository = businessConfigRepository;
    }

    @Transactional
    public AvailabilityResponse checkAvailability(CheckAvailabilityRequest request) {
        UUID tenantId = request.tenantId() != null ? request.tenantId() : DEFAULT_TENANT_ID;
        LocalDate date = request.date();
        LocalTime preferredTime = request.preferredTime();
        int partySize = request.partySize();

        ensureSlotsExist(tenantId, date);

        List<AvailabilitySlot> availableSlots = slotRepository.findAvailableSlots(tenantId, date, partySize);

        boolean preferredAvailable = preferredTime != null && availableSlots.stream()
                .anyMatch(s -> s.getStartTime().equals(preferredTime));

        List<LocalTime> alternativeTimes = List.of();
        if (!preferredAvailable && preferredTime != null) {
            alternativeTimes = availableSlots.stream()
                    .map(AvailabilitySlot::getStartTime)
                    .sorted(Comparator.comparingInt(t -> Math.abs(t.toSecondOfDay() - preferredTime.toSecondOfDay())))
                    .limit(3)
                    .toList();
        }

        List<AvailabilityResponse.SlotInfo> slotInfos = availableSlots.stream()
                .map(s -> new AvailabilityResponse.SlotInfo(
                        s.getStartTime(),
                        s.getEndTime(),
                        s.getTotalCapacity() - s.getBookedCount()
                ))
                .toList();

        boolean isOverallAvailable = preferredTime != null ? preferredAvailable : !availableSlots.isEmpty();

        return new AvailabilityResponse(
                isOverallAvailable,
                date,
                preferredTime,
                partySize,
                slotInfos,
                alternativeTimes,
                !isOverallAvailable
        );
    }

    @Transactional
    public void ensureSlotsExist(UUID tenantId, LocalDate date) {
        List<AvailabilitySlot> existing = slotRepository.findByTenantIdAndSlotDateOrderByStartTimeAsc(tenantId, date);
        if (!existing.isEmpty()) {
            return;
        }

        BusinessConfig config = businessConfigRepository.findByTenantId(tenantId)
                .orElseGet(() -> BusinessConfig.builder()
                        .tenantId(tenantId)
                        .businessName("Default Business")
                        .openingTime(LocalTime.of(11, 0))
                        .closingTime(LocalTime.of(22, 0))
                        .slotIntervalMinutes(30)
                        .maxPartySize(12)
                        .build());

        LocalTime current = config.getOpeningTime();
        int interval = config.getSlotIntervalMinutes() != null && config.getSlotIntervalMinutes() > 0 ? config.getSlotIntervalMinutes() : 30;

        List<AvailabilitySlot> slotsToSave = new ArrayList<>();
        while (current.plusMinutes(interval).isBefore(config.getClosingTime()) || current.plusMinutes(interval).equals(config.getClosingTime())) {
            LocalTime slotEnd = current.plusMinutes(interval);
            slotsToSave.add(AvailabilitySlot.builder()
                    .tenantId(tenantId)
                    .slotDate(date)
                    .startTime(current)
                    .endTime(slotEnd)
                    .totalCapacity(20)
                    .bookedCount(0)
                    .isBlocked(false)
                    .build());
            current = slotEnd;
        }

        slotRepository.saveAll(slotsToSave);
        log.info("Initialized {} availability slots for tenant {} on {}", slotsToSave.size(), tenantId, date);
    }

    @Transactional
    public void reserveCapacity(UUID tenantId, LocalDate date, LocalTime time, int partySize) {
        ensureSlotsExist(tenantId, date);
        AvailabilitySlot slot = slotRepository.findByTenantIdAndSlotDateAndStartTime(tenantId, date, time)
                .orElseGet(() -> {
                    // If exact slot was not created by opening/closing sequence (e.g. ad-hoc time or custom intervals),
                    // create slot on-demand with default 30-min window
                    LocalTime endTime = time.plusMinutes(30);
                    AvailabilitySlot newSlot = AvailabilitySlot.builder()
                            .tenantId(tenantId)
                            .slotDate(date)
                            .startTime(time)
                            .endTime(endTime)
                            .totalCapacity(20)
                            .bookedCount(0)
                            .isBlocked(false)
                            .build();
                    log.info("Created on-demand slot for tenant {} on {} at {}", tenantId, date, time);
                    return slotRepository.save(newSlot);
                });

        if (Boolean.TRUE.equals(slot.getIsBlocked())) {
            throw new IllegalStateException("Slot is blocked for reservations at " + time);
        }

        int remainingCapacity = slot.getTotalCapacity() - slot.getBookedCount();
        if (remainingCapacity < partySize) {
            throw new IllegalStateException("Insufficient capacity at " + time + ". Remaining: " + remainingCapacity + ", Requested: " + partySize);
        }

        slot.setBookedCount(slot.getBookedCount() + partySize);
        slotRepository.save(slot);
        log.info("Reserved capacity: {} seats at {} on {} for tenant {}", partySize, time, date, tenantId);
    }

    @Transactional
    public void releaseCapacity(UUID tenantId, LocalDate date, LocalTime time, int partySize) {
        slotRepository.findByTenantIdAndSlotDateAndStartTime(tenantId, date, time).ifPresent(slot -> {
            slot.setBookedCount(Math.max(0, slot.getBookedCount() - partySize));
            slotRepository.save(slot);
            log.info("Released capacity: {} seats at {} on {} for tenant {}", partySize, time, date, tenantId);
        });
    }
}
