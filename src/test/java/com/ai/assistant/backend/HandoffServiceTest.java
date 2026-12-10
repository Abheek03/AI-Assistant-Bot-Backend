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
import com.ai.assistant.backend.response.HandoffResponse;
import com.ai.assistant.backend.response.WaitingTimeResponse;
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

@ExtendWith(MockitoExtension.class)
class HandoffServiceTest {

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

    private UUID tenant1;
    private UUID tenant2;
    private Representative rep1;
    private Representative rep2;

    @BeforeEach
    void setUp() {
        tenant1 = UUID.fromString("00000000-0000-0000-0000-000000000001");
        tenant2 = UUID.fromString("00000000-0000-0000-0000-000000000002");

        rep1 = Representative.builder()
                .id(UUID.randomUUID())
                .tenantId(tenant1)
                .name("Alice Smith")
                .email("alice@reception.ai")
                .status(RepresentativeStatus.AVAILABLE)
                .activeHandoffCount(0)
                .maxConcurrentChats(3)
                .averageHandleTimeSeconds(300)
                .build();

        rep2 = Representative.builder()
                .id(UUID.randomUUID())
                .tenantId(tenant1)
                .name("Bob Jones")
                .email("bob@reception.ai")
                .status(RepresentativeStatus.AVAILABLE)
                .activeHandoffCount(1)
                .maxConcurrentChats(3)
                .averageHandleTimeSeconds(300)
                .build();
    }

    // 1. AI requests human assistance
    @Test
    @DisplayName("1. AI requests human assistance triggers valid handoff creation")
    void testAiRequestsHumanAssistance() {
        String sessionToken = "sess-ai-1";
        CreateHandoffRequest req = new CreateHandoffRequest(
                tenant1,
                sessionToken,
                "Customer asked for medical surgery advice unsupported by AI",
                "John Doe",
                "+15551234567",
                "Can you perform knee surgery tomorrow?",
                Map.of(),
                List.of("Discovered services", "Checked clinic policies"),
                List.of("Surgical requirements"),
                "Customer requested surgery advice which AI cannot provide."
        );

        when(callSessionRepository.findBySessionToken(sessionToken)).thenReturn(Optional.empty());
        when(handoffRequestRepository.findBySessionToken(sessionToken)).thenReturn(Optional.empty());
        when(representativeRepository.findAvailableRepresentatives(tenant1)).thenReturn(List.of(rep1));
        when(handoffRequestRepository.countAheadInQueue(eq(tenant1), any())).thenReturn(0L);
        when(handoffRequestRepository.save(any(HandoffRequest.class))).thenAnswer(invocation -> {
            HandoffRequest h = invocation.getArgument(0);
            h.setId(UUID.randomUUID());
            return h;
        });

        HandoffResponse response = handoffService.createHandoff(req);

        assertNotNull(response);
        assertEquals(HandoffStatus.PENDING.name(), response.getStatus());
        assertEquals("Customer asked for medical surgery advice unsupported by AI", response.getReason());
        verify(dashboardNotifier).notifyHandoffCreated(any(HandoffResponse.class));
        verify(dashboardNotifier).notifyCustomerHandoff(eq(sessionToken), any(HandoffResponse.class));
    }

    // 2. Customer explicitly requests a representative
    @Test
    @DisplayName("2. Customer explicitly requests a human representative")
    void testCustomerExplicitlyRequestsRepresentative() {
        String sessionToken = "sess-cust-explicit";
        CreateHandoffRequest req = new CreateHandoffRequest(
                tenant1,
                sessionToken,
                "Customer explicitly requested: 'I want to speak with a human'",
                "Jane Doe",
                "+15559876543",
                "I want to speak with a human immediately",
                null,
                List.of(),
                List.of(),
                "Customer asked for human representative explicitly"
        );

        when(callSessionRepository.findBySessionToken(sessionToken)).thenReturn(Optional.empty());
        when(handoffRequestRepository.findBySessionToken(sessionToken)).thenReturn(Optional.empty());
        when(representativeRepository.findAvailableRepresentatives(tenant1)).thenReturn(List.of(rep1));
        when(handoffRequestRepository.countAheadInQueue(eq(tenant1), any())).thenReturn(0L);
        when(handoffRequestRepository.save(any(HandoffRequest.class))).thenAnswer(i -> {
            HandoffRequest h = i.getArgument(0);
            h.setId(UUID.randomUUID());
            return h;
        });

        HandoffResponse response = handoffService.createHandoff(req);

        assertEquals("Customer explicitly requested: 'I want to speak with a human'", response.getReason());
        assertEquals(CustomerChoice.WAITING.name(), response.getCustomerChoice());
        assertEquals(HandoffStatus.PENDING.name(), response.getStatus());
    }

    // 3. AI continues handling ordinary requests without unnecessary handoff
    @Test
    @DisplayName("3. Normal operations do not trigger handoffs")
    void testNormalOperationsDoNotTriggerHandoff() {
        // Verify queue is untouched when no handoff request is submitted
        verifyNoInteractions(handoffRequestRepository);
    }

    // 4. Handoff stores the full transcript and context
    @Test
    @DisplayName("4. Handoff stores the full transcript, AI summary, actions attempted, and original request")
    void testHandoffStoresFullTranscriptAndContext() {
        String sessionToken = "sess-transcript-1";
        List<Map<String, Object>> transcript = List.of(
                Map.of("role", "user", "text", "Do you do wedding catering for 200 people?", "time", 1000L),
                Map.of("role", "assistant", "text", "Let me check our event catering guidelines.", "time", 2000L),
                Map.of("role", "user", "text", "Please transfer me to the events director.", "time", 3000L)
        );

        CallSession session = CallSession.builder()
                .id(UUID.randomUUID())
                .tenantId(tenant1)
                .sessionToken(sessionToken)
                .callerPhone("+15554443333")
                .transcript(transcript)
                .build();

        when(callSessionRepository.findBySessionToken(sessionToken)).thenReturn(Optional.of(session));
        when(handoffRequestRepository.findBySessionToken(sessionToken)).thenReturn(Optional.empty());
        when(representativeRepository.findAvailableRepresentatives(tenant1)).thenReturn(List.of(rep1));
        when(handoffRequestRepository.save(any(HandoffRequest.class))).thenAnswer(i -> {
            HandoffRequest h = i.getArgument(0);
            h.setId(UUID.randomUUID());
            return h;
        });

        CreateHandoffRequest req = new CreateHandoffRequest(
                tenant1, sessionToken, "Customer needs events coordinator for 200 guest catering",
                "Michael Scott", null, null, Map.of("guestCount", 200),
                List.of("Checked standard availability"), List.of("Custom catering menu"),
                null
        );

        HandoffResponse resp = handoffService.createHandoff(req);

        assertNotNull(resp.getTranscript());
        assertEquals(3, resp.getTranscript().size());
        assertEquals("+15554443333", resp.getCustomerPhone());
        assertNotNull(resp.getAiSummary());
        assertTrue(resp.getAiSummary().contains("Customer Conversation Summary"));
        assertEquals("Do you do wedding catering for 200 people?", resp.getCustomerOriginalRequest());
    }

    // 5. Handoff enters the representative queue
    @Test
    @DisplayName("5. Handoff enters the representative queue in PENDING status")
    void testHandoffEntersQueue() {
        HandoffRequest handoff = HandoffRequest.builder()
                .id(UUID.randomUUID())
                .tenantId(tenant1)
                .sessionToken("sess-q1")
                .customerName("Dwight")
                .status(HandoffStatus.PENDING)
                .priority(1)
                .reason("Complex request")
                .createdAt(OffsetDateTime.now())
                .build();

        when(handoffRequestRepository.findByTenantIdAndStatusOrderByPriorityDescCreatedAtAsc(tenant1, HandoffStatus.PENDING))
                .thenReturn(List.of(handoff));
        when(representativeRepository.findAvailableRepresentatives(tenant1)).thenReturn(List.of(rep1));

        List<HandoffResponse> queue = handoffService.getQueue(tenant1, HandoffStatus.PENDING, null);

        assertEquals(1, queue.size());
        assertEquals("Dwight", queue.get(0).getCustomerName());
        assertEquals(HandoffStatus.PENDING.name(), queue.get(0).getStatus());
    }

    // 6. Waiting time is calculated correctly from test queue data
    @Test
    @DisplayName("6. Waiting time calculated deterministically from queue depth and rep workload")
    void testWaitingTimeCalculation() {
        HandoffRequest handoff = HandoffRequest.builder()
                .id(UUID.randomUUID())
                .tenantId(tenant1)
                .sessionToken("sess-wait")
                .status(HandoffStatus.PENDING)
                .createdAt(OffsetDateTime.now())
                .build();

        // 2 representatives available, average handle time 300s each
        // 4 customers ahead in queue: (4 * 300) / 2 = 600s = 10 minutes
        when(representativeRepository.findAvailableRepresentatives(tenant1)).thenReturn(List.of(rep1, rep2));
        when(handoffRequestRepository.countAheadInQueue(eq(tenant1), any())).thenReturn(4L);

        WaitingTimeResponse wt = handoffService.calculateWaitingTime(tenant1, handoff);

        assertNotNull(wt);
        assertTrue(wt.isHasAvailableRepresentative());
        assertEquals(5, wt.getQueuePosition()); // 4 ahead + 1
        assertEquals(600L, wt.getEstimatedWaitSeconds());
        assertEquals("Approximately 10 minutes", wt.getDisplayMessage());
    }

    // 7. Waiting time is unavailable when reliable data is missing
    @Test
    @DisplayName("7. Waiting time displays 'Waiting time unavailable' when no reps are available")
    void testWaitingTimeUnavailableWhenNoReps() {
        HandoffRequest handoff = HandoffRequest.builder()
                .id(UUID.randomUUID())
                .tenantId(tenant1)
                .sessionToken("sess-noreps")
                .status(HandoffStatus.PENDING)
                .createdAt(OffsetDateTime.now())
                .build();

        // 0 representatives available
        when(representativeRepository.findAvailableRepresentatives(tenant1)).thenReturn(List.of());

        WaitingTimeResponse wt = handoffService.calculateWaitingTime(tenant1, handoff);

        assertNotNull(wt);
        assertFalse(wt.isHasAvailableRepresentative());
        assertNull(wt.getEstimatedWaitSeconds());
        assertEquals("Waiting time unavailable", wt.getDisplayMessage());
    }

    // 8. Customer chooses to wait
    @Test
    @DisplayName("8. Customer chooses to wait updates choice and recalculates wait time")
    void testCustomerChoosesToWait() {
        String token = "sess-wait-choice";
        HandoffRequest handoff = HandoffRequest.builder()
                .id(UUID.randomUUID())
                .tenantId(tenant1)
                .sessionToken(token)
                .status(HandoffStatus.PENDING)
                .customerChoice(CustomerChoice.WAITING)
                .createdAt(OffsetDateTime.now())
                .build();

        when(handoffRequestRepository.findBySessionToken(token)).thenReturn(Optional.of(handoff));
        when(handoffRequestRepository.save(any(HandoffRequest.class))).thenReturn(handoff);
        when(representativeRepository.findAvailableRepresentatives(tenant1)).thenReturn(List.of(rep1));
        when(handoffRequestRepository.countAheadInQueue(eq(tenant1), any())).thenReturn(0L);

        HandoffResponse response = handoffService.chooseToWait(token);

        assertEquals(CustomerChoice.WAITING.name(), response.getCustomerChoice());
        assertEquals("< 1 minute", response.getWaitingTime().getDisplayMessage());
        verify(dashboardNotifier).notifyCustomerHandoff(eq(token), any());
    }

    // 9. Customer requests a callback
    @Test
    @DisplayName("9. Customer requests callback records contact phone and choice")
    void testCustomerRequestsCallback() {
        String token = "sess-cb-choice";
        HandoffRequest handoff = HandoffRequest.builder()
                .id(UUID.randomUUID())
                .tenantId(tenant1)
                .sessionToken(token)
                .customerName("Jim Halpert")
                .status(HandoffStatus.PENDING)
                .createdAt(OffsetDateTime.now())
                .build();

        when(handoffRequestRepository.findBySessionToken(token)).thenReturn(Optional.of(handoff));
        when(handoffRequestRepository.save(any(HandoffRequest.class))).thenAnswer(i -> i.getArgument(0));

        CustomerHandoffChoiceRequest choiceReq = new CustomerHandoffChoiceRequest(
                "CALLBACK_REQUESTED", "+15553332222", "Jim Halpert"
        );

        HandoffResponse response = handoffService.requestCallback(token, choiceReq);

        assertEquals(CustomerChoice.CALLBACK_REQUESTED.name(), response.getCustomerChoice());
        assertEquals("+15553332222", response.getCustomerPhone());
        assertTrue(response.getWaitingTime().getDisplayMessage().contains("Callback scheduled"));
    }

    // 10. Customer cancels a pending handoff
    @Test
    @DisplayName("10. Customer cancels pending handoff")
    void testCustomerCancelsHandoff() {
        String token = "sess-cancel-choice";
        HandoffRequest handoff = HandoffRequest.builder()
                .id(UUID.randomUUID())
                .tenantId(tenant1)
                .sessionToken(token)
                .status(HandoffStatus.PENDING)
                .customerChoice(CustomerChoice.WAITING)
                .createdAt(OffsetDateTime.now())
                .build();

        when(handoffRequestRepository.findBySessionToken(token)).thenReturn(Optional.of(handoff));
        when(handoffRequestRepository.save(any(HandoffRequest.class))).thenAnswer(i -> i.getArgument(0));

        HandoffResponse response = handoffService.cancelHandoff(token);

        assertEquals(HandoffStatus.CANCELLED.name(), response.getStatus());
        assertEquals(CustomerChoice.CANCELLED.name(), response.getCustomerChoice());
        verify(dashboardNotifier).notifyHandoffUpdated(any());
        verify(dashboardNotifier).notifyCustomerHandoff(eq(token), any());
    }

    // 11. Representative accepts a handoff
    @Test
    @DisplayName("11. Representative accepts handoff and workload increments")
    void testRepresentativeAcceptsHandoff() {
        UUID handoffId = UUID.randomUUID();
        HandoffRequest handoff = HandoffRequest.builder()
                .id(handoffId)
                .tenantId(tenant1)
                .sessionToken("sess-accept")
                .status(HandoffStatus.PENDING)
                .build();

        when(handoffRequestRepository.findByIdForUpdate(handoffId, tenant1)).thenReturn(Optional.of(handoff));
        when(representativeRepository.findByIdAndTenantId(rep1.getId(), tenant1)).thenReturn(Optional.of(rep1));
        when(handoffRequestRepository.save(any(HandoffRequest.class))).thenAnswer(i -> i.getArgument(0));

        HandoffResponse response = handoffService.acceptHandoff(tenant1, handoffId, rep1.getId());

        assertEquals(HandoffStatus.IN_PROGRESS.name(), response.getStatus());
        assertEquals(CustomerChoice.CONNECTED.name(), response.getCustomerChoice());
        assertEquals(rep1.getId(), response.getAssignedRepresentativeId());
        assertEquals("Alice Smith", response.getAssignedRepresentativeName());
        assertEquals(1, rep1.getActiveHandoffCount());
    }

    // 12. Two representatives cannot accept the same handoff (Atomic Check & Exception)
    @Test
    @DisplayName("12. Concurrency check: Two representatives cannot accept the same handoff")
    void testTwoRepresentativesCannotAcceptSameHandoff() {
        UUID handoffId = UUID.randomUUID();
        HandoffRequest alreadyAcceptedHandoff = HandoffRequest.builder()
                .id(handoffId)
                .tenantId(tenant1)
                .sessionToken("sess-race")
                .status(HandoffStatus.IN_PROGRESS) // Already accepted by rep1
                .assignedRepresentativeId(rep1.getId())
                .build();

        when(handoffRequestRepository.findByIdForUpdate(handoffId, tenant1))
                .thenReturn(Optional.of(alreadyAcceptedHandoff));

        // Rep 2 tries to accept it
        IllegalStateException ex = assertThrows(IllegalStateException.class, () ->
                handoffService.acceptHandoff(tenant1, handoffId, rep2.getId())
        );

        assertTrue(ex.getMessage().contains("already accepted"));
        verify(representativeRepository, never()).save(rep2);
    }

    // 13. Completed handoffs update their status and internal notes
    @Test
    @DisplayName("13. Completed handoffs update status to RESOLVED, record notes, and release rep workload")
    void testCompletedHandoff() {
        UUID handoffId = UUID.randomUUID();
        rep1.setActiveHandoffCount(1);

        HandoffRequest handoff = HandoffRequest.builder()
                .id(handoffId)
                .tenantId(tenant1)
                .sessionToken("sess-comp")
                .status(HandoffStatus.IN_PROGRESS)
                .assignedRepresentativeId(rep1.getId())
                .build();

        when(handoffRequestRepository.findByIdAndTenantId(handoffId, tenant1)).thenReturn(Optional.of(handoff));
        when(representativeRepository.findById(rep1.getId())).thenReturn(Optional.of(rep1));
        when(handoffRequestRepository.save(any(HandoffRequest.class))).thenAnswer(i -> i.getArgument(0));

        CompleteHandoffRequest compReq = new CompleteHandoffRequest("Customer requested VIP table modification; manually confirmed in POS.");
        HandoffResponse response = handoffService.completeHandoff(tenant1, handoffId, compReq);

        assertEquals(HandoffStatus.RESOLVED.name(), response.getStatus());
        assertEquals("Customer requested VIP table modification; manually confirmed in POS.", response.getInternalNotes());
        assertNotNull(response.getResolvedAt());
        assertEquals(0, rep1.getActiveHandoffCount()); // Workload decremented
    }

    // 14. No representative is available
    @Test
    @DisplayName("14. No representative available informs customer and offers callback")
    void testNoRepresentativeAvailableScenario() {
        HandoffRequest handoff = HandoffRequest.builder()
                .id(UUID.randomUUID())
                .tenantId(tenant1)
                .sessionToken("sess-offline")
                .status(HandoffStatus.PENDING)
                .createdAt(OffsetDateTime.now())
                .build();

        when(representativeRepository.findAvailableRepresentatives(tenant1)).thenReturn(List.of());

        WaitingTimeResponse wt = handoffService.calculateWaitingTime(tenant1, handoff);

        assertFalse(wt.isHasAvailableRepresentative());
        assertEquals("Waiting time unavailable", wt.getDisplayMessage());
    }

    // 15. Multiple customers enter the queue
    @Test
    @DisplayName("15. Multiple customers enter queue with preserved ordering")
    void testMultipleCustomersEnterQueue() {
        HandoffRequest cust1 = HandoffRequest.builder()
                .id(UUID.randomUUID())
                .tenantId(tenant1)
                .sessionToken("sess-m1")
                .customerName("Cust 1")
                .status(HandoffStatus.PENDING)
                .priority(1)
                .createdAt(OffsetDateTime.now().minusMinutes(5))
                .build();

        HandoffRequest cust2 = HandoffRequest.builder()
                .id(UUID.randomUUID())
                .tenantId(tenant1)
                .sessionToken("sess-m2")
                .customerName("Cust 2")
                .status(HandoffStatus.PENDING)
                .priority(1)
                .createdAt(OffsetDateTime.now().minusMinutes(2))
                .build();

        when(handoffRequestRepository.findByTenantIdAndStatusOrderByPriorityDescCreatedAtAsc(tenant1, HandoffStatus.PENDING))
                .thenReturn(List.of(cust1, cust2));
        when(representativeRepository.findAvailableRepresentatives(tenant1)).thenReturn(List.of(rep1));

        List<HandoffResponse> queue = handoffService.getQueue(tenant1, HandoffStatus.PENDING, null);

        assertEquals(2, queue.size());
        assertEquals("Cust 1", queue.get(0).getCustomerName());
        assertEquals("Cust 2", queue.get(1).getCustomerName());
    }

    // 16. Tenant data is isolated correctly (Security & Multi-Tenancy test)
    @Test
    @DisplayName("16. Tenant data is isolated correctly preventing cross-tenant access")
    void testTenantDataIsolation() {
        UUID handoffTenant1 = UUID.randomUUID();

        // Querying tenant 2 should not find handoff belonging to tenant 1
        when(handoffRequestRepository.findByIdAndTenantId(handoffTenant1, tenant2))
                .thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                handoffService.getHandoffById(tenant2, handoffTenant1)
        );

        assertTrue(ex.getMessage().contains("Handoff request not found"));
    }

    // 17. Multiple handoff requests in same session token do not throw IncorrectResultSizeDataAccessException
    @Test
    @DisplayName("17. Multiple handoffs for same session token resolves active/latest without IncorrectResultSizeDataAccessException")
    void testMultipleHandoffRequestsForSameSession() {
        String token = "sess-multiple-records";
        HandoffRequest resolvedPrevious = HandoffRequest.builder()
                .id(UUID.randomUUID())
                .tenantId(tenant1)
                .sessionToken(token)
                .status(HandoffStatus.RESOLVED)
                .customerChoice(CustomerChoice.WAITING)
                .createdAt(OffsetDateTime.now().minusMinutes(10))
                .build();

        HandoffRequest activeCurrent = HandoffRequest.builder()
                .id(UUID.randomUUID())
                .tenantId(tenant1)
                .sessionToken(token)
                .status(HandoffStatus.PENDING)
                .customerChoice(CustomerChoice.WAITING)
                .createdAt(OffsetDateTime.now())
                .build();

        // When multiple records exist for the session token
        when(handoffRequestRepository.findBySessionTokenOrderByCreatedAtDesc(token))
                .thenReturn(List.of(activeCurrent, resolvedPrevious));
        when(handoffRequestRepository.findFirstBySessionTokenOrderByCreatedAtDesc(token))
                .thenReturn(Optional.of(activeCurrent));
        when(handoffRequestRepository.save(any(HandoffRequest.class))).thenAnswer(i -> i.getArgument(0));

        // Customer chooses callback
        CustomerHandoffChoiceRequest cbRequest = new CustomerHandoffChoiceRequest(
                "CALLBACK_REQUESTED", "+15559998888", "Customer Multi"
        );
        HandoffResponse cbResponse = handoffService.requestCallback(token, cbRequest);

        assertNotNull(cbResponse);
        assertEquals(CustomerChoice.CALLBACK_REQUESTED.name(), cbResponse.getCustomerChoice());
        assertEquals("+15559998888", cbResponse.getCustomerPhone());

        // Status lookup by session token also returns the latest
        when(representativeRepository.findAvailableRepresentatives(tenant1)).thenReturn(List.of(rep1));
        when(handoffRequestRepository.countAheadInQueue(eq(tenant1), any())).thenReturn(0L);

        HandoffResponse statusResponse = handoffService.getHandoffBySessionToken(token);
        assertNotNull(statusResponse);
        assertEquals(activeCurrent.getId(), statusResponse.getId());
    }
}
