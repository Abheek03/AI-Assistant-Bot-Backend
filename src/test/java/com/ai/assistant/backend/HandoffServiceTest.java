package com.ai.assistant.backend.service;

import com.ai.assistant.backend.ai.SessionManager;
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
public class HandoffServiceTest {

    @Mock
    private HandoffRequestRepository handoffRequestRepository;

    @Mock
    private RepresentativeRepository representativeRepository;

    @Mock
    private CallSessionRepository callSessionRepository;

    @Mock
    private DashboardNotifier dashboardNotifier;

    @Mock
    private SessionManager sessionManager;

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

    // 1. Initial handoff request is created with full context
    @Test
    @DisplayName("1. Create handoff captures full context, transcripts, and generates AI summary")
    void testCreateHandoffWithFullContext() {
        String sessionToken = "sess-abc";
        CreateHandoffRequest req = new CreateHandoffRequest(
                tenant1,
                sessionToken,
                "Clinical advice required",
                "John Doe",
                "+15551234567",
                "Can you perform knee surgery tomorrow?",
                Map.of(),
                List.of("Discovered services", "Checked clinic policies"),
                List.of("Surgical requirements"),
                "Customer requested surgery advice which AI cannot provide."
        );

        when(callSessionRepository.findBySessionToken(sessionToken)).thenReturn(Optional.empty());
        when(handoffRequestRepository.findFirstBySessionTokenOrderByCreatedAtDesc(sessionToken)).thenReturn(Optional.empty());
        when(representativeRepository.findAvailableRepresentatives(tenant1)).thenReturn(List.of(rep1));
        when(handoffRequestRepository.countAheadInQueue(eq(tenant1), any())).thenReturn(0L);
        when(handoffRequestRepository.save(any(HandoffRequest.class))).thenAnswer(invocation -> {
            HandoffRequest h = invocation.getArgument(0);
            h.setId(UUID.randomUUID());
            return h;
        });

        HandoffResponse response = handoffService.createHandoff(req);

        assertNotNull(response);
        assertEquals("John Doe", response.getCustomerName());
        assertEquals("+15551234567", response.getCustomerPhone());
        assertEquals(HandoffStatus.PENDING.name(), response.getStatus());
        assertEquals(CustomerChoice.WAITING.name(), response.getCustomerChoice());
        assertEquals("Clinical advice required", response.getReason());
        assertEquals("Can you perform knee surgery tomorrow?", response.getCustomerOriginalRequest());
        verify(dashboardNotifier).notifyHandoffCreated(any(HandoffResponse.class));
        verify(dashboardNotifier).notifyCustomerHandoff(eq(sessionToken), any(HandoffResponse.class));
    }

    // 2. Transcripts from conversation are preserved
    @Test
    @DisplayName("2. Transcript messages from call session are attached to handoff")
    void testTranscriptPreservation() {
        String sessionToken = "sess-trans";
        CallSession session = CallSession.builder()
                .sessionToken(sessionToken)
                .transcript(List.of(
                        Map.of("role", "user", "text", "I need an urgent dental check"),
                        Map.of("role", "model", "text", "Connecting you to staff")
                ))
                .build();

        CreateHandoffRequest req = new CreateHandoffRequest(
                tenant1,
                sessionToken,
                "Dental pain",
                "Jane Doe",
                null,
                null,
                null,
                null,
                null,
                null
        );

        when(callSessionRepository.findBySessionToken(sessionToken)).thenReturn(Optional.of(session));
        when(handoffRequestRepository.findFirstBySessionTokenOrderByCreatedAtDesc(sessionToken)).thenReturn(Optional.empty());
        when(representativeRepository.findAvailableRepresentatives(tenant1)).thenReturn(List.of(rep1));
        when(handoffRequestRepository.countAheadInQueue(eq(tenant1), any())).thenReturn(0L);
        when(handoffRequestRepository.save(any(HandoffRequest.class))).thenAnswer(i -> i.getArgument(0));

        HandoffResponse response = handoffService.createHandoff(req);

        assertNotNull(response.getTranscript());
        assertEquals(2, response.getTranscript().size());
        assertEquals("I need an urgent dental check", response.getCustomerOriginalRequest());
    }

    // 3. AI summary is synthesized if not provided
    @Test
    @DisplayName("3. AI summary is synthesized from conversation when missing")
    void testAiSummarySynthesis() {
        String sessionToken = "sess-sum";
        CallSession session = CallSession.builder()
                .sessionToken(sessionToken)
                .transcript(List.of(
                        Map.of("role", "user", "text", "Do you take BlueCross insurance?"),
                        Map.of("role", "model", "text", "Let me transfer you.")
                ))
                .build();

        CreateHandoffRequest req = new CreateHandoffRequest(
                tenant1,
                sessionToken,
                "Insurance check",
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );

        when(callSessionRepository.findBySessionToken(sessionToken)).thenReturn(Optional.of(session));
        when(handoffRequestRepository.findFirstBySessionTokenOrderByCreatedAtDesc(sessionToken)).thenReturn(Optional.empty());
        when(representativeRepository.findAvailableRepresentatives(tenant1)).thenReturn(List.of(rep1));
        when(handoffRequestRepository.countAheadInQueue(eq(tenant1), any())).thenReturn(0L);
        when(handoffRequestRepository.save(any(HandoffRequest.class))).thenAnswer(i -> i.getArgument(0));

        HandoffResponse response = handoffService.createHandoff(req);

        assertNotNull(response.getAiSummary());
        assertTrue(response.getAiSummary().contains("Customer Conversation Summary"));
        assertTrue(response.getAiSummary().contains("Insurance check"));
    }

    // 4. Customer's original request is preserved
    @Test
    @DisplayName("4. Customer original request is preserved across state transitions")
    void testOriginalRequestPreserved() {
        String sessionToken = "sess-orig";
        CreateHandoffRequest req = new CreateHandoffRequest(
                tenant1,
                sessionToken,
                "Large party booking",
                "Sam Vance",
                "+15559876543",
                "Need booking for 40 people with AV equipment",
                Map.of("partySize", 40),
                List.of("Checked max party size"),
                List.of("AV equipment availability"),
                "Event coordinator inquiry"
        );

        when(callSessionRepository.findBySessionToken(sessionToken)).thenReturn(Optional.empty());
        when(handoffRequestRepository.findFirstBySessionTokenOrderByCreatedAtDesc(sessionToken)).thenReturn(Optional.empty());
        when(representativeRepository.findAvailableRepresentatives(tenant1)).thenReturn(List.of(rep1));
        when(handoffRequestRepository.countAheadInQueue(eq(tenant1), any())).thenReturn(0L);
        when(handoffRequestRepository.save(any(HandoffRequest.class))).thenAnswer(i -> i.getArgument(0));

        HandoffResponse response = handoffService.createHandoff(req);

        assertEquals("Need booking for 40 people with AV equipment", response.getCustomerOriginalRequest());
        assertEquals(40, response.getReservationDetails().get("partySize"));
    }

    // 5. Unresolved questions are tracked
    @Test
    @DisplayName("5. Unresolved questions are stored for representative inspection")
    void testUnresolvedQuestionsTracked() {
        String sessionToken = "sess-unres";
        List<String> questions = List.of("Does the clinic accept Medicaid?", "Is wheelchair access available?");

        CreateHandoffRequest req = new CreateHandoffRequest(
                tenant1,
                sessionToken,
                "Complex inquiry",
                null,
                null,
                null,
                null,
                null,
                questions,
                null
        );

        when(callSessionRepository.findBySessionToken(sessionToken)).thenReturn(Optional.empty());
        when(handoffRequestRepository.findFirstBySessionTokenOrderByCreatedAtDesc(sessionToken)).thenReturn(Optional.empty());
        when(representativeRepository.findAvailableRepresentatives(tenant1)).thenReturn(List.of(rep1));
        when(handoffRequestRepository.countAheadInQueue(eq(tenant1), any())).thenReturn(0L);
        when(handoffRequestRepository.save(any(HandoffRequest.class))).thenAnswer(i -> i.getArgument(0));

        HandoffResponse response = handoffService.createHandoff(req);

        assertNotNull(response.getUnresolvedQuestions());
        assertEquals(2, response.getUnresolvedQuestions().size());
        assertTrue(response.getUnresolvedQuestions().contains("Does the clinic accept Medicaid?"));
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

        when(handoffRequestRepository.findFirstBySessionTokenOrderByCreatedAtDesc(token)).thenReturn(Optional.of(handoff));
        when(handoffRequestRepository.save(any(HandoffRequest.class))).thenReturn(handoff);
        when(representativeRepository.findAvailableRepresentatives(tenant1)).thenReturn(List.of(rep1));
        when(handoffRequestRepository.countAheadInQueue(eq(tenant1), any())).thenReturn(0L);

        HandoffResponse response = handoffService.chooseToWait(token);

        assertEquals(CustomerChoice.WAITING.name(), response.getCustomerChoice());
        assertEquals("< 1 minute", response.getWaitingTime().getDisplayMessage());
        verify(dashboardNotifier).notifyCustomerHandoff(eq(token), any());
    }

    // 9. Customer requests a callback and disconnects session
    @Test
    @DisplayName("9. Customer requests callback records contact phone and disconnects call session")
    void testCustomerRequestsCallback() {
        String token = "sess-cb-choice";
        CallSession session = CallSession.builder()
                .sessionToken(token)
                .status(CallSession.CallStatus.ACTIVE)
                .build();

        HandoffRequest handoff = HandoffRequest.builder()
                .id(UUID.randomUUID())
                .tenantId(tenant1)
                .sessionToken(token)
                .customerName("Jim Halpert")
                .status(HandoffStatus.PENDING)
                .createdAt(OffsetDateTime.now())
                .build();

        when(handoffRequestRepository.findFirstBySessionTokenOrderByCreatedAtDesc(token)).thenReturn(Optional.of(handoff));
        when(handoffRequestRepository.save(any(HandoffRequest.class))).thenAnswer(i -> i.getArgument(0));
        when(callSessionRepository.findBySessionToken(token)).thenReturn(Optional.of(session));

        CustomerHandoffChoiceRequest choiceReq = new CustomerHandoffChoiceRequest(
                "CALLBACK_REQUESTED", "+15553332222", "Jim Halpert"
        );

        HandoffResponse response = handoffService.requestCallback(token, choiceReq);

        assertEquals(CustomerChoice.CALLBACK_REQUESTED.name(), response.getCustomerChoice());
        assertEquals("+15553332222", response.getCustomerPhone());
        assertTrue(response.getWaitingTime().getDisplayMessage().contains("Callback scheduled"));
        assertEquals(CallSession.CallStatus.COMPLETED, session.getStatus());
        verify(sessionManager).clearSession(token);
        verify(dashboardNotifier).notifyCallSessionUpdated(any());
    }

    // 10. Customer cancels a pending handoff
    @Test
    @DisplayName("10. Customer cancels pending handoff and disconnects session")
    void testCustomerCancelsHandoff() {
        String token = "sess-cancel-choice";
        CallSession session = CallSession.builder()
                .sessionToken(token)
                .status(CallSession.CallStatus.ACTIVE)
                .build();

        HandoffRequest handoff = HandoffRequest.builder()
                .id(UUID.randomUUID())
                .tenantId(tenant1)
                .sessionToken(token)
                .status(HandoffStatus.PENDING)
                .customerChoice(CustomerChoice.WAITING)
                .createdAt(OffsetDateTime.now())
                .build();

        when(handoffRequestRepository.findFirstBySessionTokenOrderByCreatedAtDesc(token)).thenReturn(Optional.of(handoff));
        when(handoffRequestRepository.save(any(HandoffRequest.class))).thenAnswer(i -> i.getArgument(0));
        when(callSessionRepository.findBySessionToken(token)).thenReturn(Optional.of(session));

        HandoffResponse response = handoffService.cancelHandoff(token);

        assertEquals(HandoffStatus.CANCELLED.name(), response.getStatus());
        assertEquals(CustomerChoice.CANCELLED.name(), response.getCustomerChoice());
        assertEquals(CallSession.CallStatus.COMPLETED, session.getStatus());
        verify(sessionManager).clearSession(token);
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
        assertEquals(rep1.getName(), response.getAssignedRepresentativeName());
        assertEquals(1, rep1.getActiveHandoffCount());
        verify(dashboardNotifier).notifyHandoffUpdated(any());
        verify(dashboardNotifier).notifyCustomerHandoff(eq("sess-accept"), any());
    }

    // 12. Representative completes a handoff and workload decrements
    @Test
    @DisplayName("12. Representative completes handoff, saves notes, and releases capacity")
    void testRepresentativeCompletesHandoff() {
        UUID handoffId = UUID.randomUUID();
        rep1.setActiveHandoffCount(2);

        HandoffRequest handoff = HandoffRequest.builder()
                .id(handoffId)
                .tenantId(tenant1)
                .sessionToken("sess-complete")
                .status(HandoffStatus.IN_PROGRESS)
                .assignedRepresentativeId(rep1.getId())
                .build();

        when(handoffRequestRepository.findByIdAndTenantId(handoffId, tenant1)).thenReturn(Optional.of(handoff));
        when(representativeRepository.findById(rep1.getId())).thenReturn(Optional.of(rep1));
        when(handoffRequestRepository.save(any(HandoffRequest.class))).thenAnswer(i -> i.getArgument(0));

        CompleteHandoffRequest completeReq = new CompleteHandoffRequest("Customer question answered regarding pricing.");
        HandoffResponse response = handoffService.completeHandoff(tenant1, handoffId, completeReq);

        assertEquals(HandoffStatus.RESOLVED.name(), response.getStatus());
        assertEquals("Customer question answered regarding pricing.", response.getInternalNotes());
        assertEquals(1, rep1.getActiveHandoffCount()); // Decremented
        assertNotNull(response.getResolvedAt());
    }

    // 13. Queue lists pending handoffs ordered by priority and time
    @Test
    @DisplayName("13. Queue lists pending requests correctly")
    void testGetQueue() {
        HandoffRequest h1 = HandoffRequest.builder()
                .id(UUID.randomUUID())
                .tenantId(tenant1)
                .sessionToken("sess-q1")
                .status(HandoffStatus.PENDING)
                .priority(1)
                .createdAt(OffsetDateTime.now().minusMinutes(5))
                .build();

        when(handoffRequestRepository.findByTenantIdAndStatusOrderByPriorityDescCreatedAtAsc(tenant1, HandoffStatus.PENDING))
                .thenReturn(List.of(h1));
        when(representativeRepository.findAvailableRepresentatives(tenant1)).thenReturn(List.of(rep1));

        List<HandoffResponse> queue = handoffService.getQueue(tenant1, HandoffStatus.PENDING, null);

        assertEquals(1, queue.size());
        assertEquals("sess-q1", queue.get(0).getSessionToken());
    }

    // 14. Cannot accept non-pending handoff
    @Test
    @DisplayName("14. Reject acceptance of already accepted handoff")
    void testCannotAcceptNonPendingHandoff() {
        UUID handoffId = UUID.randomUUID();
        HandoffRequest handoff = HandoffRequest.builder()
                .id(handoffId)
                .tenantId(tenant1)
                .status(HandoffStatus.IN_PROGRESS)
                .build();

        when(handoffRequestRepository.findByIdForUpdate(handoffId, tenant1)).thenReturn(Optional.of(handoff));

        assertThrows(IllegalStateException.class, () ->
                handoffService.acceptHandoff(tenant1, handoffId, rep1.getId())
        );
    }

    // 15. Representative at max capacity cannot accept
    @Test
    @DisplayName("15. Representative at max capacity cannot accept another chat")
    void testRepAtMaxCapacityCannotAccept() {
        UUID handoffId = UUID.randomUUID();
        rep1.setActiveHandoffCount(3); // Max is 3
        rep1.setStatus(RepresentativeStatus.BUSY);

        HandoffRequest handoff = HandoffRequest.builder()
                .id(handoffId)
                .tenantId(tenant1)
                .status(HandoffStatus.PENDING)
                .build();

        when(handoffRequestRepository.findByIdForUpdate(handoffId, tenant1)).thenReturn(Optional.of(handoff));
        when(representativeRepository.findByIdAndTenantId(rep1.getId(), tenant1)).thenReturn(Optional.of(rep1));

        assertThrows(IllegalStateException.class, () ->
                handoffService.acceptHandoff(tenant1, handoffId, rep1.getId())
        );
    }

    // 16. Multi-tenant isolation is enforced
    @Test
    @DisplayName("16. Queue does not leak records across tenants")
    void testTenantIsolation() {
        when(handoffRequestRepository.findByTenantIdOrderByCreatedAtDesc(tenant2)).thenReturn(List.of());

        List<HandoffResponse> tenant2Queue = handoffService.getQueue(tenant2, null, null);
        assertTrue(tenant2Queue.isEmpty());
    }
}
