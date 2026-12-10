package com.ai.assistant.backend;

import com.ai.assistant.backend.converter.DtoConverter;
import com.ai.assistant.backend.domain.entity.Waitlist;
import com.ai.assistant.backend.repository.WaitlistRepository;
import com.ai.assistant.backend.request.AddToWaitlistRequest;
import com.ai.assistant.backend.response.WaitlistResponse;
import com.ai.assistant.backend.service.DashboardNotifier;
import com.ai.assistant.backend.service.WaitlistService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WaitlistServiceTest {

    @Mock
    private WaitlistRepository waitlistRepository;

    @Mock
    private DashboardNotifier dashboardNotifier;

    @Spy
    private DtoConverter dtoConverter = new DtoConverter();

    @InjectMocks
    private WaitlistService waitlistService;

    private UUID tenantId;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
    }

    @Test
    @DisplayName("Add to waitlist saves entry and triggers dashboard broadcast")
    void testAddToWaitlistSuccess() {
        var request = new AddToWaitlistRequest(
                tenantId,
                "Charlie Brown",
                "+15554445555",
                "charlie@example.com",
                LocalDate.now().plusDays(1),
                LocalTime.of(20, 0),
                2,
                "High table preferred"
        );

        when(waitlistRepository.save(any(Waitlist.class))).thenAnswer(i -> {
            Waitlist w = i.getArgument(0);
            w.setId(UUID.randomUUID());
            return w;
        });

        WaitlistResponse response = waitlistService.addToWaitlist(request);

        assertNotNull(response);
        assertEquals("Charlie Brown", response.getCustomerName());
        assertEquals("WAITING", response.getStatus());
        verify(waitlistRepository).save(any(Waitlist.class));
        verify(dashboardNotifier).notifyWaitlistUpdated(any());
    }

    @Test
    @DisplayName("Update waitlist status transitions state properly")
    void testUpdateWaitlistStatus() {
        UUID entryId = UUID.randomUUID();
        Waitlist existing = Waitlist.builder()
                .id(entryId)
                .tenantId(tenantId)
                .customerName("Lucy")
                .customerPhone("+15556667777")
                .requestedDate(LocalDate.now())
                .requestedTime(LocalTime.of(19, 0))
                .partySize(4)
                .status(Waitlist.WaitlistStatus.WAITING)
                .build();

        when(waitlistRepository.findById(entryId)).thenReturn(Optional.of(existing));
        when(waitlistRepository.save(any(Waitlist.class))).thenAnswer(i -> i.getArgument(0));

        WaitlistResponse updated = waitlistService.updateWaitlistStatus(tenantId, entryId, Waitlist.WaitlistStatus.CONVERTED);

        assertNotNull(updated);
        assertEquals("CONVERTED", updated.getStatus());
        verify(dashboardNotifier).notifyWaitlistUpdated(any());
    }
}
