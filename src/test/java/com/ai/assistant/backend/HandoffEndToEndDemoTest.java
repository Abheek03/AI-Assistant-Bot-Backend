package com.ai.assistant.backend;

import com.ai.assistant.backend.converter.DtoConverter;
import com.ai.assistant.backend.domain.entity.CallSession;
import com.ai.assistant.backend.domain.entity.HandoffRequest;
import com.ai.assistant.backend.domain.entity.HandoffRequest.CustomerChoice;
import com.ai.assistant.backend.domain.entity.HandoffRequest.HandoffStatus;
import com.ai.assistant.backend.domain.entity.Representative;
import com.ai.assistant.backend.domain.entity.Representative.RepresentativeStatus;
import com.ai.assistant.backend.repository.CallSessionRepository;
import com.ai.assistant.backend.repository.HandoffRequestRepository;
import com.ai.assistant.backend.repository.RepresentativeRepository;
import com.ai.assistant.backend.request.CompleteHandoffRequest;
import com.ai.assistant.backend.request.CreateHandoffRequest;
import com.ai.assistant.backend.request.CustomerHandoffChoiceRequest;
import com.ai.assistant.backend.response.CallSessionResponse;
import com.ai.assistant.backend.response.HandoffResponse;
import com.ai.assistant.backend.service.CallSessionService;
import com.ai.assistant.backend.service.DashboardNotifier;
import com.ai.assistant.backend.service.HandoffService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Section 8 End-to-End Demo Scenario Test:
 * Covers the full repeatable lifecycle for both:
 * 1. Wait for representative & accept/resolve path
 * 2. Callback request path
 */
@ExtendWith(MockitoExtension.class)
class HandoffEndToEndDemoTest {

    @Mock
    private HandoffRequestRepository handoffRequestRepository;

    @Mock
    private RepresentativeRepository representativeRepository;

    @Mock
    private CallSessionRepository callSessionRepository;

    @Mock
    private DashboardNotifier dashboardNotifier;

    @Spy
    private DtoConverter dtoConverter = new DtoConverter();

    @InjectMocks
    private HandoffService handoffService;

    private CallSessionService callSessionService;

    private UUID tenantId;
    private Representative repSarah;

    @BeforeEach
    void setUp() {
        tenantId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        callSessionService = new CallSessionService(callSessionRepository, dashboardNotifier, dtoConverter);

        repSarah = Representative.builder()
                .id(UUID.fromString("00000000-0000-0000-0000-000000000011"))
                .tenantId(tenantId)
                .name("Sarah Jenkins")
                .email("sarah.jenkins@reception.ai")
                .status(RepresentativeStatus.AVAILABLE)
                .activeHandoffCount(0)
                .maxConcurrentChats(3)
                .averageHandleTimeSeconds(300)
                .build();
    }

    @Test
    @DisplayName("End-to-End Scenario: Browser voice conversation -> AI handoff -> Wait -> Rep accepts -> Rep completes")
    void testEndToEndHandoffWaitAndAcceptScenario() {
        // Step 1: Customer starts a browser voice conversation
        when(callSessionRepository.save(any(CallSession.class))).thenAnswer(i -> {
            CallSession s = i.getArgument(0);
            s.setId(UUID.randomUUID());
            return s;
        });

        CallSessionResponse sessionResp = callSessionService.createSession(
                tenantId,
                "+15551234567",
                CallSession.ChannelType.BROWSER_VOICE
        );
        assertNotNull(sessionResp);
        assertEquals("BROWSER_VOICE", sessionResp.getChannel());
        String sessionToken = sessionResp.getSessionToken();

        CallSession sessionEntity = CallSession.builder()
                .id(sessionResp.getId())
                .tenantId(tenantId)
                .sessionToken(sessionToken)
                .callerPhone("+15551234567")
                .status(CallSession.CallStatus.ACTIVE)
                .transcript(new ArrayList<>(List.of(
                        Map.of("role", "user", "text", "I need to book a 50-person corporate conference room with custom audio equipment and catering.", "time", 1000L),
                        Map.of("role", "assistant", "text", "Our online system can only book rooms up to 12 persons. Let me connect you with a coordinator who can arrange this for you. [HANDOFF]", "time", 2000L)
                )))
                .build();

        when(callSessionRepository.findBySessionToken(sessionToken)).thenReturn(Optional.of(sessionEntity));

        // Step 2 & 3: Customer asks for something AI cannot handle, AI creates handoff request
        when(handoffRequestRepository.findBySessionToken(sessionToken)).thenReturn(Optional.empty());
        when(representativeRepository.findAvailableRepresentatives(tenantId)).thenReturn(List.of(repSarah));
        when(handoffRequestRepository.countAheadInQueue(eq(tenantId), any())).thenReturn(0L);

        HandoffRequest inMemoryHandoff = new HandoffRequest();
        when(handoffRequestRepository.save(any(HandoffRequest.class))).thenAnswer(i -> {
            HandoffRequest h = i.getArgument(0);
            if (h.getId() == null) h.setId(UUID.randomUUID());
            inMemoryHandoff.setId(h.getId());
            inMemoryHandoff.setTenantId(h.getTenantId());
            inMemoryHandoff.setSessionId(h.getSessionId());
            inMemoryHandoff.setSessionToken(h.getSessionToken());
            inMemoryHandoff.setCustomerName(h.getCustomerName());
            inMemoryHandoff.setCustomerPhone(h.getCustomerPhone());
            inMemoryHandoff.setCustomerChoice(h.getCustomerChoice());
            inMemoryHandoff.setStatus(h.getStatus());
            inMemoryHandoff.setPriority(h.getPriority());
            inMemoryHandoff.setReason(h.getReason());
            inMemoryHandoff.setCustomerOriginalRequest(h.getCustomerOriginalRequest());
            inMemoryHandoff.setAiSummary(h.getAiSummary());
            inMemoryHandoff.setTranscript(h.getTranscript());
            inMemoryHandoff.setAssignedRepresentativeId(h.getAssignedRepresentativeId());
            inMemoryHandoff.setAssignedAt(h.getAssignedAt());
            inMemoryHandoff.setResolvedAt(h.getResolvedAt());
            inMemoryHandoff.setInternalNotes(h.getInternalNotes());
            return h;
        });

        CreateHandoffRequest createReq = new CreateHandoffRequest(
                tenantId,
                sessionToken,
                "Request exceeds online room capacity (50 persons vs max 12)",
                "David Mitchell",
                "+15551234567",
                "I need to book a 50-person corporate conference room with custom audio equipment and catering.",
                Map.of("attendees", 50, "service", "corporate_room"),
                List.of("Checked room capacity limit"),
                List.of("Audio equipment availability", "Custom catering invoice"),
                null
        );

        HandoffResponse handoffResp = handoffService.createHandoff(createReq);

        // Step 4: Customer sees waiting-time estimate
        assertNotNull(handoffResp);
        assertEquals(HandoffStatus.PENDING.name(), handoffResp.getStatus());
        assertEquals("< 1 minute", handoffResp.getWaitingTime().getDisplayMessage());
        assertTrue(handoffResp.getWaitingTime().isHasAvailableRepresentative());
        assertEquals("+15551234567", handoffResp.getCustomerPhone());

        // Step 5: Customer chooses to wait
        when(handoffRequestRepository.findBySessionToken(sessionToken)).thenReturn(Optional.of(inMemoryHandoff));
        HandoffResponse waitChoiceResp = handoffService.chooseToWait(sessionToken);
        assertEquals(CustomerChoice.WAITING.name(), waitChoiceResp.getCustomerChoice());
        assertEquals(HandoffStatus.PENDING.name(), waitChoiceResp.getStatus());

        // Step 6: Representative sees the incoming request on the dashboard
        when(handoffRequestRepository.findByTenantIdAndStatusOrderByPriorityDescCreatedAtAsc(tenantId, HandoffStatus.PENDING))
                .thenReturn(List.of(inMemoryHandoff));
        List<HandoffResponse> dashboardQueue = handoffService.getQueue(tenantId, HandoffStatus.PENDING, null);
        assertEquals(1, dashboardQueue.size());
        assertEquals(handoffResp.getId(), dashboardQueue.get(0).getId());

        // Step 7: Representative opens the request and reviews transcript and summary
        when(handoffRequestRepository.findByIdAndTenantId(inMemoryHandoff.getId(), tenantId))
                .thenReturn(Optional.of(inMemoryHandoff));
        HandoffResponse details = handoffService.getHandoffById(tenantId, inMemoryHandoff.getId());
        assertNotNull(details.getTranscript());
        assertEquals(2, details.getTranscript().size());
        assertNotNull(details.getAiSummary());
        assertTrue(details.getAiSummary().contains("Customer Conversation Summary"));

        // Step 8 & 9: Representative accepts the request & customer sees rep is available
        when(handoffRequestRepository.findByIdForUpdate(inMemoryHandoff.getId(), tenantId))
                .thenReturn(Optional.of(inMemoryHandoff));
        when(representativeRepository.findByIdAndTenantId(repSarah.getId(), tenantId))
                .thenReturn(Optional.of(repSarah));

        HandoffResponse acceptedResp = handoffService.acceptHandoff(tenantId, inMemoryHandoff.getId(), repSarah.getId());
        assertEquals(HandoffStatus.IN_PROGRESS.name(), acceptedResp.getStatus());
        assertEquals(CustomerChoice.CONNECTED.name(), acceptedResp.getCustomerChoice());
        assertEquals("Sarah Jenkins", acceptedResp.getAssignedRepresentativeName());
        assertEquals(1, repSarah.getActiveHandoffCount());
        verify(dashboardNotifier, atLeastOnce()).notifyCustomerHandoff(eq(sessionToken), any());

        // Step 10: Representative completes the handoff with internal notes
        when(representativeRepository.findById(repSarah.getId())).thenReturn(Optional.of(repSarah));
        CompleteHandoffRequest compReq = new CompleteHandoffRequest("Allocated Hall B for 50 attendees with catering invoice #9812.");
        HandoffResponse completedResp = handoffService.completeHandoff(tenantId, inMemoryHandoff.getId(), compReq);

        assertEquals(HandoffStatus.RESOLVED.name(), completedResp.getStatus());
        assertEquals("Allocated Hall B for 50 attendees with catering invoice #9812.", completedResp.getInternalNotes());
        assertNotNull(completedResp.getResolvedAt());
        assertEquals(0, repSarah.getActiveHandoffCount()); // Workload freed up
    }

    @Test
    @DisplayName("End-to-End Scenario: Customer chooses callback path -> Rep views and resolves")
    void testEndToEndCallbackPathScenario() {
        String sessionToken = "sess-cb-demo";
        HandoffRequest handoff = HandoffRequest.builder()
                .id(UUID.randomUUID())
                .tenantId(tenantId)
                .sessionToken(sessionToken)
                .customerName("Emily Rose")
                .status(HandoffStatus.PENDING)
                .customerChoice(CustomerChoice.WAITING)
                .reason("Customer needs consultation pricing")
                .createdAt(OffsetDateTime.now())
                .build();

        when(handoffRequestRepository.findBySessionToken(sessionToken)).thenReturn(Optional.of(handoff));
        when(handoffRequestRepository.save(any(HandoffRequest.class))).thenAnswer(i -> i.getArgument(0));

        // Customer chooses callback
        CustomerHandoffChoiceRequest cbRequest = new CustomerHandoffChoiceRequest(
                "CALLBACK_REQUESTED",
                "+15557778888",
                "Emily Rose"
        );
        HandoffResponse cbResponse = handoffService.requestCallback(sessionToken, cbRequest);

        assertEquals(CustomerChoice.CALLBACK_REQUESTED.name(), cbResponse.getCustomerChoice());
        assertEquals("+15557778888", cbResponse.getCustomerPhone());
        assertTrue(cbResponse.getWaitingTime().getDisplayMessage().contains("Callback scheduled"));

        // Representative views callback list
        when(handoffRequestRepository.findByTenantIdAndCustomerChoiceOrderByCreatedAtAsc(tenantId, CustomerChoice.CALLBACK_REQUESTED))
                .thenReturn(List.of(handoff));
        when(representativeRepository.findAvailableRepresentatives(tenantId)).thenReturn(List.of(repSarah));

        List<HandoffResponse> callbackQueue = handoffService.getQueue(tenantId, null, CustomerChoice.CALLBACK_REQUESTED);
        assertEquals(1, callbackQueue.size());
        assertEquals("+15557778888", callbackQueue.get(0).getCustomerPhone());

        // Representative completes callback
        when(handoffRequestRepository.findByIdAndTenantId(handoff.getId(), tenantId)).thenReturn(Optional.of(handoff));
        HandoffResponse resolvedCb = handoffService.completeHandoff(tenantId, handoff.getId(), new CompleteHandoffRequest("Called customer back and sent price catalog."));

        assertEquals(HandoffStatus.RESOLVED.name(), resolvedCb.getStatus());
        assertEquals("Called customer back and sent price catalog.", resolvedCb.getInternalNotes());
    }
}
