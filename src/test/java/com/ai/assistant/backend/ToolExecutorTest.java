package com.ai.assistant.backend;

import com.ai.assistant.backend.ai.ToolExecutor;
import com.ai.assistant.backend.request.AddToWaitlistRequest;
import com.ai.assistant.backend.request.CheckAvailabilityRequest;
import com.ai.assistant.backend.request.CreateReservationRequest;
import com.ai.assistant.backend.response.AvailabilityResponse;
import com.ai.assistant.backend.response.BusinessConfigResponse;
import com.ai.assistant.backend.response.ReservationResponse;
import com.ai.assistant.backend.response.WaitlistResponse;
import com.ai.assistant.backend.service.AvailabilityService;
import com.ai.assistant.backend.service.BusinessConfigService;
import com.ai.assistant.backend.service.CallSessionService;
import com.ai.assistant.backend.service.ReservationService;
import com.ai.assistant.backend.service.WaitlistService;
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
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ToolExecutorTest {

    @Mock
    private AvailabilityService availabilityService;

    @Mock
    private ReservationService reservationService;

    @Mock
    private WaitlistService waitlistService;

    @Mock
    private BusinessConfigService businessConfigService;

    @Mock
    private CallSessionService callSessionService;

    @InjectMocks
    private ToolExecutor toolExecutor;

    private UUID tenantId;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
    }

    @Test
    @DisplayName("ToolExecutor executes discover_services to inspect offerings")
    void testExecuteDiscoverServices() {
        when(businessConfigService.getConfig(tenantId))
                .thenReturn(BusinessConfigResponse.builder()
                        .businessName("City Dental Clinic")
                        .businessType("HEALTHCARE")
                        .bookableServices(List.of(
                                Map.of("id", "cleaning", "name", "Dental Cleaning", "durationMinutes", 45),
                                Map.of("id", "whitening", "name", "Teeth Whitening", "durationMinutes", 60)
                        ))
                        .build());

        Map<String, Object> result = toolExecutor.execute("discover_services", Map.of(), tenantId, "sess-123");

        assertEquals("SUCCESS", result.get("status"));
        assertEquals("City Dental Clinic", result.get("businessName"));
        assertEquals("HEALTHCARE", result.get("businessType"));
        assertNotNull(result.get("bookableServices"));
    }

    @Test
    @DisplayName("ToolExecutor dispatches check_availability correctly")
    void testExecuteCheckAvailability() {
        when(availabilityService.checkAvailability(any(CheckAvailabilityRequest.class)))
                .thenReturn(AvailabilityResponse.builder()
                        .available(true)
                        .date(LocalDate.now().plusDays(1))
                        .requestedTime(LocalTime.of(19, 0))
                        .partySize(2)
                        .message("Slot available")
                        .build());

        Map<String, Object> args = Map.of(
                "date", LocalDate.now().plusDays(1).toString(),
                "time", "19:00",
                "partySize", 2
        );

        Map<String, Object> result = toolExecutor.execute("check_availability", args, tenantId, "sess-123");

        assertEquals("SUCCESS", result.get("status"));
        assertEquals(true, result.get("available"));
    }

    @Test
    @DisplayName("ToolExecutor creates industry-neutral appointment with serviceName and staffMember")
    void testExecuteCreateAppointment() {
        UUID resId = UUID.randomUUID();
        when(reservationService.createReservation(any(CreateReservationRequest.class)))
                .thenReturn(ReservationResponse.builder()
                        .id(resId)
                        .confirmationCode("RES-998877")
                        .customerName("Eva Green")
                        .reservationDate(LocalDate.now().plusDays(1))
                        .reservationTime(LocalTime.of(15, 0))
                        .partySize(1)
                        .serviceName("Hair Coloring")
                        .staffMember("Senior Stylist Marco")
                        .resourceName("Chair 3")
                        .status("CONFIRMED")
                        .build());

        Map<String, Object> args = Map.of(
                "customerName", "Eva Green",
                "customerPhone", "+15558889999",
                "reservationDate", LocalDate.now().plusDays(1).toString(),
                "reservationTime", "15:00",
                "partySize", 1,
                "serviceName", "Hair Coloring",
                "staffMember", "Senior Stylist Marco",
                "resourceName", "Chair 3"
        );

        Map<String, Object> result = toolExecutor.execute("create_reservation", args, tenantId, "sess-test-token");

        assertEquals("SUCCESS", result.get("status"));
        assertEquals("RES-998877", result.get("confirmationCode"));
        assertEquals("Hair Coloring", result.get("serviceName"));
        verify(callSessionService).linkReservation("sess-test-token", resId);
    }

    @Test
    @DisplayName("ToolExecutor executes human handoff and records reason")
    void testExecuteHumanHandoff() {
        Map<String, Object> args = Map.of("reason", "Customer requested manager");

        Map<String, Object> result = toolExecutor.execute("request_human_handoff", args, tenantId, "sess-handoff");

        assertEquals("SUCCESS", result.get("status"));
        assertTrue((Boolean) result.get("handoffInitiated"));
        verify(callSessionService).recordHandoff("sess-handoff", "Customer requested manager");
    }

    @Test
    @DisplayName("ToolExecutor handles unknown tool gracefully")
    void testExecuteUnknownTool() {
        Map<String, Object> result = toolExecutor.execute("non_existent_tool", Map.of(), tenantId, null);
        assertEquals("ERROR", result.get("status"));
        assertTrue(result.get("message").toString().contains("Unknown tool"));
    }
}
