package com.ai.assistant.backend;

import com.ai.assistant.backend.domain.entity.AvailabilitySlot;
import com.ai.assistant.backend.domain.entity.BusinessConfig;
import com.ai.assistant.backend.repository.AvailabilitySlotRepository;
import com.ai.assistant.backend.repository.BusinessConfigRepository;
import com.ai.assistant.backend.request.CheckAvailabilityRequest;
import com.ai.assistant.backend.response.AvailabilityResponse;
import com.ai.assistant.backend.service.AvailabilityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AvailabilityServiceTest {

    @Mock
    private AvailabilitySlotRepository slotRepository;

    @Mock
    private BusinessConfigRepository businessConfigRepository;

    @InjectMocks
    private AvailabilityService availabilityService;

    private UUID tenantId;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
    }

    @Test
    @DisplayName("checkAvailability returns available when slot has capacity")
    void testCheckAvailabilitySuccess() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalTime time = LocalTime.of(18, 0);

        AvailabilitySlot slot = AvailabilitySlot.builder()
                .tenantId(tenantId)
                .slotDate(date)
                .startTime(time)
                .endTime(time.plusMinutes(30))
                .totalCapacity(20)
                .bookedCount(2)
                .isBlocked(false)
                .build();

        when(slotRepository.findByTenantIdAndSlotDateOrderByStartTimeAsc(tenantId, date))
                .thenReturn(List.of(slot));
        when(slotRepository.findAvailableSlots(tenantId, date, 2))
                .thenReturn(List.of(slot));

        AvailabilityResponse response = availabilityService.checkAvailability(
                new CheckAvailabilityRequest(tenantId, date, time, 2)
        );

        assertNotNull(response);
        assertTrue(response.isAvailable());
        assertEquals(date, response.getDate());
        assertEquals(time, response.getRequestedTime());
        assertFalse(response.isWaitlistSuggested());
    }

    @Test
    @DisplayName("checkAvailability suggests alternatives when preferred slot is full")
    void testCheckAvailabilitySuggestsAlternatives() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalTime requestedTime = LocalTime.of(19, 0);
        LocalTime altTime1 = LocalTime.of(19, 30);
        LocalTime altTime2 = LocalTime.of(20, 0);

        AvailabilitySlot altSlot1 = AvailabilitySlot.builder()
                .tenantId(tenantId)
                .slotDate(date)
                .startTime(altTime1)
                .endTime(altTime1.plusMinutes(30))
                .totalCapacity(20)
                .bookedCount(0)
                .isBlocked(false)
                .build();

        AvailabilitySlot altSlot2 = AvailabilitySlot.builder()
                .tenantId(tenantId)
                .slotDate(date)
                .startTime(altTime2)
                .endTime(altTime2.plusMinutes(30))
                .totalCapacity(20)
                .bookedCount(0)
                .isBlocked(false)
                .build();

        when(slotRepository.findByTenantIdAndSlotDateOrderByStartTimeAsc(tenantId, date))
                .thenReturn(List.of(altSlot1, altSlot2));
        when(slotRepository.findAvailableSlots(tenantId, date, 4))
                .thenReturn(List.of(altSlot1, altSlot2));

        AvailabilityResponse response = availabilityService.checkAvailability(
                new CheckAvailabilityRequest(tenantId, date, requestedTime, 4)
        );

        assertNotNull(response);
        assertFalse(response.isAvailable());
        assertFalse(response.getSuggestedAlternativeTimes().isEmpty());
        assertTrue(response.getSuggestedAlternativeTimes().contains(altTime1));
        assertTrue(response.isWaitlistSuggested());
    }

    @Test
    @DisplayName("reserveCapacity throws if slot exceeds total capacity")
    void testReserveCapacityThrowsIfFull() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalTime time = LocalTime.of(18, 0);

        AvailabilitySlot slot = AvailabilitySlot.builder()
                .tenantId(tenantId)
                .slotDate(date)
                .startTime(time)
                .endTime(time.plusMinutes(30))
                .totalCapacity(10)
                .bookedCount(8)
                .isBlocked(false)
                .build();

        when(slotRepository.findByTenantIdAndSlotDateOrderByStartTimeAsc(tenantId, date))
                .thenReturn(List.of(slot));
        when(slotRepository.findByTenantIdAndSlotDateAndStartTime(tenantId, date, time))
                .thenReturn(Optional.of(slot));

        assertThrows(IllegalStateException.class, () ->
                availabilityService.reserveCapacity(tenantId, date, time, 4)
        );
    }

    @Test
    @DisplayName("reserveCapacity creates slot on-demand if time does not match regular interval")
    void testReserveCapacityCreatesSlotOnDemand() {
        LocalDate date = LocalDate.now().plusDays(1);
        LocalTime adHocTime = LocalTime.of(10, 15);

        when(slotRepository.findByTenantIdAndSlotDateOrderByStartTimeAsc(tenantId, date))
                .thenReturn(List.of());
        when(businessConfigRepository.findByTenantId(tenantId)).thenReturn(Optional.empty());
        when(slotRepository.findByTenantIdAndSlotDateAndStartTime(tenantId, date, adHocTime))
                .thenReturn(Optional.empty());
        when(slotRepository.save(any(AvailabilitySlot.class))).thenAnswer(i -> i.getArgument(0));

        assertDoesNotThrow(() -> availabilityService.reserveCapacity(tenantId, date, adHocTime, 2));
        verify(slotRepository, atLeastOnce()).save(any(AvailabilitySlot.class));
    }
}
