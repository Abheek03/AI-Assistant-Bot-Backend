package com.ai.assistant.backend;

import com.ai.assistant.backend.converter.DtoConverter;
import com.ai.assistant.backend.domain.entity.Reservation;
import com.ai.assistant.backend.repository.ReservationRepository;
import com.ai.assistant.backend.request.CreateReservationRequest;
import com.ai.assistant.backend.request.UpdateReservationRequest;
import com.ai.assistant.backend.response.ReservationResponse;
import com.ai.assistant.backend.service.AvailabilityService;
import com.ai.assistant.backend.service.DashboardNotifier;
import com.ai.assistant.backend.service.ReservationService;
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
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock
    private ReservationRepository reservationRepository;

    @Mock
    private AvailabilityService availabilityService;

    @Mock
    private DashboardNotifier dashboardNotifier;

    @Spy
    private DtoConverter dtoConverter = new DtoConverter();

    @InjectMocks
    private ReservationService reservationService;

    private UUID tenantId;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
    }

    @Test
    @DisplayName("Create reservation successfully saves and broadcasts event")
    void testCreateReservationSuccess() {
        var request = new CreateReservationRequest(
                tenantId,
                "Alice Smith",
                "+15559876543",
                "alice@example.com",
                LocalDate.now().plusDays(2),
                LocalTime.of(19, 0),
                4,
                "Window table"
        );

        doNothing().when(availabilityService).reserveCapacity(any(), any(), any(), anyInt());

        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation r = invocation.getArgument(0);
            r.setId(UUID.randomUUID());
            return r;
        });

        ReservationResponse response = reservationService.createReservation(request);

        assertNotNull(response);
        assertEquals("Alice Smith", response.getCustomerName());
        assertEquals("CONFIRMED", response.getStatus());
        assertNotNull(response.getConfirmationCode());
        verify(availabilityService, times(1)).reserveCapacity(eq(tenantId), eq(request.reservationDate()), eq(request.reservationTime()), eq(4));
        verify(dashboardNotifier, times(1)).notifyReservationCreated(any());
    }

    @Test
    @DisplayName("Create industry-neutral appointment (dental/salon/clinic) with service and staff")
    void testCreateIndustryNeutralAppointment() {
        var request = new CreateReservationRequest(
                tenantId,
                "Sarah Connor",
                "+15553216549",
                "sarah@example.com",
                LocalDate.now().plusDays(3),
                LocalTime.of(14, 0),
                1,
                "Dental Cleaning & Exam",
                "Dr. John Smith",
                "Operatory Room 2",
                "First time patient"
        );

        doNothing().when(availabilityService).reserveCapacity(any(), any(), any(), anyInt());

        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation r = invocation.getArgument(0);
            r.setId(UUID.randomUUID());
            return r;
        });

        ReservationResponse response = reservationService.createReservation(request);

        assertNotNull(response);
        assertEquals("Sarah Connor", response.getCustomerName());
        assertEquals("Dental Cleaning & Exam", response.getServiceName());
        assertEquals("Dr. John Smith", response.getStaffMember());
        assertEquals("Operatory Room 2", response.getResourceName());
        assertEquals(1, response.getPartySize());
        assertEquals("CONFIRMED", response.getStatus());
        verify(availabilityService).reserveCapacity(eq(tenantId), eq(request.reservationDate()), eq(request.reservationTime()), eq(1));
        verify(dashboardNotifier).notifyReservationCreated(any());
    }

    @Test
    @DisplayName("Create reservation throws when capacity is unavailable")
    void testCreateReservationFailsWhenSlotFull() {
        var request = new CreateReservationRequest(
                tenantId,
                "Bob Jones",
                "+15551112233",
                null,
                LocalDate.now().plusDays(1),
                LocalTime.of(18, 0),
                8,
                null
        );

        doThrow(new IllegalStateException("Not enough seats available"))
                .when(availabilityService).reserveCapacity(any(), any(), any(), anyInt());

        assertThrows(IllegalStateException.class, () -> reservationService.createReservation(request));
        verify(reservationRepository, never()).save(any());
        verify(dashboardNotifier, never()).notifyReservationCreated(any());
    }

    @Test
    @DisplayName("Update appointment updates service, staff, and reschedule dates")
    void testUpdateAppointmentServiceAndStaff() {
        String code = "RES-APPT1";
        LocalDate oldDate = LocalDate.now().plusDays(1);
        LocalTime oldTime = LocalTime.of(10, 0);
        LocalDate newDate = LocalDate.now().plusDays(2);
        LocalTime newTime = LocalTime.of(11, 0);

        Reservation existing = Reservation.builder()
                .id(UUID.randomUUID())
                .tenantId(tenantId)
                .confirmationCode(code)
                .customerName("Michael Scott")
                .customerPhone("+15550001111")
                .reservationDate(oldDate)
                .reservationTime(oldTime)
                .partySize(1)
                .serviceName("Haircut & Beard Trim")
                .staffMember("Stylist James")
                .status(Reservation.ReservationStatus.CONFIRMED)
                .build();

        when(reservationRepository.findByTenantIdAndConfirmationCode(eq(tenantId), eq(code)))
                .thenReturn(Optional.of(existing));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(i -> i.getArgument(0));

        UpdateReservationRequest updateReq = new UpdateReservationRequest(
                newDate, newTime, 1, "Deluxe Hair & Beard Treatment", "Stylist Emma", "Chair 4",
                null, null, null, "Added scalp massage"
        );
        ReservationResponse updated = reservationService.updateReservation(tenantId, code, updateReq);

        assertNotNull(updated);
        assertEquals(newDate, updated.getReservationDate());
        assertEquals(newTime, updated.getReservationTime());
        assertEquals("Deluxe Hair & Beard Treatment", updated.getServiceName());
        assertEquals("Stylist Emma", updated.getStaffMember());
        assertEquals("Chair 4", updated.getResourceName());

        verify(availabilityService).releaseCapacity(tenantId, oldDate, oldTime, 1);
        verify(availabilityService).reserveCapacity(tenantId, newDate, newTime, 1);
        verify(dashboardNotifier).notifyReservationUpdated(any());
    }

    @Test
    @DisplayName("Cancel reservation changes status to CANCELLED and releases capacity")
    void testCancelReservation() {
        String code = "RES-CANCEL";
        LocalDate resDate = LocalDate.now().plusDays(3);
        LocalTime resTime = LocalTime.of(19, 30);

        Reservation existing = Reservation.builder()
                .id(UUID.randomUUID())
                .tenantId(tenantId)
                .confirmationCode(code)
                .customerName("Jane Doe")
                .customerPhone("+15552223333")
                .reservationDate(resDate)
                .reservationTime(resTime)
                .partySize(3)
                .status(Reservation.ReservationStatus.CONFIRMED)
                .build();

        when(reservationRepository.findByTenantIdAndConfirmationCode(eq(tenantId), eq(code)))
                .thenReturn(Optional.of(existing));
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(i -> i.getArgument(0));

        ReservationResponse cancelled = reservationService.cancelReservation(tenantId, code);

        assertNotNull(cancelled);
        assertEquals("CANCELLED", cancelled.getStatus());
        verify(availabilityService).releaseCapacity(tenantId, resDate, resTime, 3);
        verify(dashboardNotifier).notifyReservationCancelled(any());
    }

    @Test
    @DisplayName("Get by confirmation code returns reservation response")
    void testGetByConfirmationCode() {
        String code = "RES-FINDME";
        Reservation r = Reservation.builder()
                .id(UUID.randomUUID())
                .tenantId(tenantId)
                .confirmationCode(code)
                .customerName("Sam")
                .customerPhone("+15553334444")
                .reservationDate(LocalDate.now().plusDays(1))
                .reservationTime(LocalTime.of(12, 0))
                .partySize(2)
                .status(Reservation.ReservationStatus.CONFIRMED)
                .build();

        when(reservationRepository.findByTenantIdAndConfirmationCode(eq(tenantId), eq(code)))
                .thenReturn(Optional.of(r));

        ReservationResponse response = reservationService.getByConfirmationCode(tenantId, code);
        assertNotNull(response);
        assertEquals("Sam", response.getCustomerName());
        assertEquals(code, response.getConfirmationCode());
    }
}
