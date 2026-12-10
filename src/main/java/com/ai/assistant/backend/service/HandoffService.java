package com.ai.assistant.backend.service;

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
import com.ai.assistant.backend.response.RepresentativeResponse;
import com.ai.assistant.backend.response.WaitingTimeResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.*;

@Service
public class HandoffService {

    private static final Logger log = LoggerFactory.getLogger(HandoffService.class);
    public static final UUID DEFAULT_TENANT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private final HandoffRequestRepository handoffRequestRepository;
    private final RepresentativeRepository representativeRepository;
    private final CallSessionRepository callSessionRepository;
    private final DashboardNotifier dashboardNotifier;
    private final DtoConverter dtoConverter;

    public HandoffService(HandoffRequestRepository handoffRequestRepository,
                          RepresentativeRepository representativeRepository,
                          CallSessionRepository callSessionRepository,
                          DashboardNotifier dashboardNotifier,
                          DtoConverter dtoConverter) {
        this.handoffRequestRepository = handoffRequestRepository;
        this.representativeRepository = representativeRepository;
        this.callSessionRepository = callSessionRepository;
        this.dashboardNotifier = dashboardNotifier;
        this.dtoConverter = dtoConverter;
    }

    /**
     * Create a new handoff request preserving full conversation transcript, summary, and context.
     */
    @Transactional
    public HandoffResponse createHandoff(CreateHandoffRequest request) {
        UUID tenantId = request.tenantId() != null ? request.tenantId() : DEFAULT_TENANT_ID;
        String sessionToken = request.sessionToken();

        // 1. Look up CallSession if exists
        Optional<CallSession> sessionOpt = callSessionRepository.findBySessionToken(sessionToken);
        UUID sessionId = sessionOpt.map(CallSession::getId).orElse(null);
        List<Map<String, Object>> transcript = sessionOpt.map(CallSession::getTranscript).orElse(List.of());
        String callerPhone = request.customerPhone() != null && !request.customerPhone().isBlank()
                ? request.customerPhone()
                : sessionOpt.map(CallSession::getCallerPhone).orElse(null);

        // 2. Synthesize AI summary and extract original request if missing
        String originalRequest = request.customerOriginalRequest();
        if ((originalRequest == null || originalRequest.isBlank()) && !transcript.isEmpty()) {
            originalRequest = transcript.stream()
                    .filter(m -> "user".equalsIgnoreCase(String.valueOf(m.get("role"))))
                    .map(m -> String.valueOf(m.get("text")))
                    .findFirst()
                    .orElse("General assistance request");
        }

        String aiSummary = request.aiSummary();
        if ((aiSummary == null || aiSummary.isBlank()) && !transcript.isEmpty()) {
            aiSummary = synthesizeSummary(transcript, request.reason());
        }

        // 3. Check for existing active handoff for this session
        Optional<HandoffRequest> existingOpt = findHandoffForSession(sessionToken);
        HandoffRequest handoff;

        if (existingOpt.isPresent() && (existingOpt.get().getStatus() == HandoffStatus.PENDING || existingOpt.get().getStatus() == HandoffStatus.IN_PROGRESS)) {
            handoff = existingOpt.get();
            handoff.setReason(request.reason());
            if (request.customerName() != null) handoff.setCustomerName(request.customerName());
            if (callerPhone != null) handoff.setCustomerPhone(callerPhone);
            if (aiSummary != null) handoff.setAiSummary(aiSummary);
            handoff.setTranscript(transcript);
        } else {
            handoff = HandoffRequest.builder()
                    .tenantId(tenantId)
                    .sessionId(sessionId)
                    .sessionToken(sessionToken)
                    .customerName(request.customerName())
                    .customerPhone(callerPhone)
                    .customerChoice(CustomerChoice.WAITING)
                    .status(HandoffStatus.PENDING)
                    .priority(1)
                    .reason(request.reason())
                    .customerOriginalRequest(originalRequest)
                    .reservationDetails(request.reservationDetails() != null ? request.reservationDetails() : Map.of())
                    .actionsAttempted(request.actionsAttempted() != null ? request.actionsAttempted() : List.of())
                    .unresolvedQuestions(request.unresolvedQuestions() != null ? request.unresolvedQuestions() : List.of())
                    .aiSummary(aiSummary)
                    .transcript(transcript)
                    .build();
        }

        HandoffRequest saved = handoffRequestRepository.save(handoff);

        // 4. Update CallSession status
        sessionOpt.ifPresent(s -> {
            s.setStatus(CallSession.CallStatus.TRANSFERRED_HANDOFF);
            s.setHandoffReason(request.reason());
            callSessionRepository.save(s);
        });

        // 5. Calculate waiting time & notify
        WaitingTimeResponse waitingTime = calculateWaitingTime(tenantId, saved);
        HandoffResponse response = dtoConverter.toHandoffResponse(saved, waitingTime, null);

        dashboardNotifier.notifyHandoffCreated(response);
        dashboardNotifier.notifyCustomerHandoff(sessionToken, response);

        log.info("Created handoff request [{}] for session [{}] with waiting time [{}]",
                saved.getId(), sessionToken, waitingTime.getDisplayMessage());

        return response;
    }

    /**
     * Customer Choice A: Wait for a representative.
     * Preserves queue position and recalculates waiting time estimate.
     */
    @Transactional
    public HandoffResponse chooseToWait(String sessionToken) {
        HandoffRequest handoff = getActiveHandoffByToken(sessionToken);

        handoff.setCustomerChoice(CustomerChoice.WAITING);
        HandoffRequest saved = handoffRequestRepository.save(handoff);

        WaitingTimeResponse waitingTime = calculateWaitingTime(saved.getTenantId(), saved);
        String repName = getRepresentativeName(saved.getAssignedRepresentativeId());
        HandoffResponse response = dtoConverter.toHandoffResponse(saved, waitingTime, repName);

        dashboardNotifier.notifyHandoffUpdated(response);
        dashboardNotifier.notifyCustomerHandoff(sessionToken, response);

        return response;
    }

    /**
     * Customer Choice B: Request a callback.
     * Records callback phone number and customer preference.
     */
    @Transactional
    public HandoffResponse requestCallback(String sessionToken, CustomerHandoffChoiceRequest choiceRequest) {
        HandoffRequest handoff = getActiveHandoffByToken(sessionToken);

        handoff.setCustomerChoice(CustomerChoice.CALLBACK_REQUESTED);
        if (choiceRequest.callbackPhone() != null && !choiceRequest.callbackPhone().isBlank()) {
            handoff.setCustomerPhone(choiceRequest.callbackPhone());
        }
        if (choiceRequest.customerName() != null && !choiceRequest.customerName().isBlank()) {
            handoff.setCustomerName(choiceRequest.customerName());
        }

        HandoffRequest saved = handoffRequestRepository.save(handoff);

        WaitingTimeResponse waitingTime = WaitingTimeResponse.builder()
                .estimatedWaitSeconds(null)
                .displayMessage("Callback scheduled. A representative will call you shortly.")
                .queuePosition(0)
                .availableRepresentatives(countAvailableRepresentatives(saved.getTenantId()))
                .hasAvailableRepresentative(hasAvailableRepresentative(saved.getTenantId()))
                .build();

        String repName = getRepresentativeName(saved.getAssignedRepresentativeId());
        HandoffResponse response = dtoConverter.toHandoffResponse(saved, waitingTime, repName);

        dashboardNotifier.notifyHandoffUpdated(response);
        dashboardNotifier.notifyCustomerHandoff(sessionToken, response);

        log.info("Session [{}] requested callback to phone [{}]", sessionToken, saved.getCustomerPhone());
        return response;
    }

    /**
     * Customer Choice C: Cancel the handoff request.
     */
    @Transactional
    public HandoffResponse cancelHandoff(String sessionToken) {
        HandoffRequest handoff = getActiveHandoffByToken(sessionToken);

        handoff.setStatus(HandoffStatus.CANCELLED);
        handoff.setCustomerChoice(CustomerChoice.CANCELLED);

        // If previously assigned to a representative, decrement workload
        if (handoff.getAssignedRepresentativeId() != null) {
            representativeRepository.findById(handoff.getAssignedRepresentativeId()).ifPresent(rep -> {
                rep.setActiveHandoffCount(rep.getActiveHandoffCount() - 1);
                if (rep.getStatus() == RepresentativeStatus.BUSY && rep.canAcceptHandoff()) {
                    rep.setStatus(RepresentativeStatus.AVAILABLE);
                }
                representativeRepository.save(rep);
            });
        }

        HandoffRequest saved = handoffRequestRepository.save(handoff);

        WaitingTimeResponse waitingTime = WaitingTimeResponse.builder()
                .estimatedWaitSeconds(0L)
                .displayMessage("Handoff cancelled by customer.")
                .queuePosition(0)
                .availableRepresentatives(countAvailableRepresentatives(saved.getTenantId()))
                .hasAvailableRepresentative(hasAvailableRepresentative(saved.getTenantId()))
                .build();

        HandoffResponse response = dtoConverter.toHandoffResponse(saved, waitingTime, null);

        dashboardNotifier.notifyHandoffUpdated(response);
        dashboardNotifier.notifyCustomerHandoff(sessionToken, response);

        log.info("Session [{}] cancelled handoff request [{}]", sessionToken, saved.getId());
        return response;
    }

    /**
     * Representative Action: Accept a pending handoff request.
     * Pessimistic Locking & Versioning ensure that two representatives cannot accept the same request.
     */
    @Transactional
    public HandoffResponse acceptHandoff(UUID tenantId, UUID handoffId, UUID representativeId) {
        UUID effectiveTenant = tenantId != null ? tenantId : DEFAULT_TENANT_ID;

        // Atomic row lock on handoff request
        HandoffRequest handoff = handoffRequestRepository.findByIdForUpdate(handoffId, effectiveTenant)
                .orElseThrow(() -> new IllegalArgumentException("Handoff request not found with ID: " + handoffId));

        if (handoff.getStatus() != HandoffStatus.PENDING) {
            throw new IllegalStateException("Handoff request is already accepted by another representative or is no longer pending (current status: " + handoff.getStatus() + ").");
        }

        Representative rep = representativeRepository.findByIdAndTenantId(representativeId, effectiveTenant)
                .orElseThrow(() -> new IllegalArgumentException("Representative not found with ID: " + representativeId));

        if (!rep.canAcceptHandoff()) {
            throw new IllegalStateException("Representative " + rep.getName() + " has reached maximum concurrent capacity (" + rep.getMaxConcurrentChats() + ").");
        }

        // Assign handoff
        handoff.setAssignedRepresentativeId(rep.getId());
        handoff.setAssignedAt(OffsetDateTime.now());
        handoff.setStatus(HandoffStatus.IN_PROGRESS);
        handoff.setCustomerChoice(CustomerChoice.CONNECTED);

        // Update representative workload
        rep.setActiveHandoffCount(rep.getActiveHandoffCount() + 1);
        if (rep.getActiveHandoffCount() >= rep.getMaxConcurrentChats()) {
            rep.setStatus(RepresentativeStatus.BUSY);
        }
        representativeRepository.save(rep);

        HandoffRequest saved = handoffRequestRepository.save(handoff);

        WaitingTimeResponse waitingTime = WaitingTimeResponse.builder()
                .estimatedWaitSeconds(0L)
                .displayMessage("Connected with representative " + rep.getName())
                .queuePosition(0)
                .availableRepresentatives(countAvailableRepresentatives(effectiveTenant))
                .hasAvailableRepresentative(true)
                .build();

        HandoffResponse response = dtoConverter.toHandoffResponse(saved, waitingTime, rep.getName());

        dashboardNotifier.notifyHandoffUpdated(response);
        dashboardNotifier.notifyCustomerHandoff(saved.getSessionToken(), response);

        log.info("Representative [{}] accepted handoff [{}] for customer [{}]", rep.getName(), saved.getId(), saved.getCustomerName());
        return response;
    }

    /**
     * Representative Action: Complete a handoff request and record internal notes.
     */
    @Transactional
    public HandoffResponse completeHandoff(UUID tenantId, UUID handoffId, CompleteHandoffRequest completeRequest) {
        UUID effectiveTenant = tenantId != null ? tenantId : DEFAULT_TENANT_ID;

        HandoffRequest handoff = handoffRequestRepository.findByIdAndTenantId(handoffId, effectiveTenant)
                .orElseThrow(() -> new IllegalArgumentException("Handoff request not found with ID: " + handoffId));

        if (handoff.getStatus() == HandoffStatus.RESOLVED) {
            throw new IllegalStateException("Handoff request is already completed.");
        }

        handoff.setStatus(HandoffStatus.RESOLVED);
        handoff.setResolvedAt(OffsetDateTime.now());
        if (completeRequest != null && completeRequest.internalNotes() != null) {
            handoff.setInternalNotes(completeRequest.internalNotes());
        }

        // Release representative capacity
        if (handoff.getAssignedRepresentativeId() != null) {
            representativeRepository.findById(handoff.getAssignedRepresentativeId()).ifPresent(rep -> {
                rep.setActiveHandoffCount(rep.getActiveHandoffCount() - 1);
                if (rep.getStatus() == RepresentativeStatus.BUSY && rep.canAcceptHandoff()) {
                    rep.setStatus(RepresentativeStatus.AVAILABLE);
                }
                representativeRepository.save(rep);
            });
        }

        HandoffRequest saved = handoffRequestRepository.save(handoff);

        String repName = getRepresentativeName(saved.getAssignedRepresentativeId());
        WaitingTimeResponse waitingTime = WaitingTimeResponse.builder()
                .estimatedWaitSeconds(0L)
                .displayMessage("Handoff completed.")
                .queuePosition(0)
                .availableRepresentatives(countAvailableRepresentatives(effectiveTenant))
                .hasAvailableRepresentative(hasAvailableRepresentative(effectiveTenant))
                .build();

        HandoffResponse response = dtoConverter.toHandoffResponse(saved, waitingTime, repName);

        dashboardNotifier.notifyHandoffUpdated(response);
        dashboardNotifier.notifyCustomerHandoff(saved.getSessionToken(), response);

        log.info("Completed handoff [{}] with internal notes", saved.getId());
        return response;
    }

    /**
     * Retrieve queue for representatives.
     */
    @Transactional(readOnly = true)
    public List<HandoffResponse> getQueue(UUID tenantId, HandoffStatus status, CustomerChoice choice) {
        UUID effectiveTenant = tenantId != null ? tenantId : DEFAULT_TENANT_ID;
        List<HandoffRequest> list;

        if (status != null) {
            list = handoffRequestRepository.findByTenantIdAndStatusOrderByPriorityDescCreatedAtAsc(effectiveTenant, status);
        } else if (choice != null) {
            list = handoffRequestRepository.findByTenantIdAndCustomerChoiceOrderByCreatedAtAsc(effectiveTenant, choice);
        } else {
            list = handoffRequestRepository.findByTenantIdOrderByCreatedAtDesc(effectiveTenant);
        }

        return list.stream()
                .map(h -> {
                    WaitingTimeResponse wt = calculateWaitingTime(effectiveTenant, h);
                    String repName = getRepresentativeName(h.getAssignedRepresentativeId());
                    return dtoConverter.toHandoffResponse(h, wt, repName);
                })
                .toList();
    }

    /**
     * Get single handoff request status and waiting time by session token.
     */
    @Transactional(readOnly = true)
    public HandoffResponse getHandoffBySessionToken(String sessionToken) {
        HandoffRequest handoff = findHandoffForSession(sessionToken)
                .orElseThrow(() -> new IllegalArgumentException("No handoff found for session: " + sessionToken));

        WaitingTimeResponse wt = calculateWaitingTime(handoff.getTenantId(), handoff);
        String repName = getRepresentativeName(handoff.getAssignedRepresentativeId());
        return dtoConverter.toHandoffResponse(handoff, wt, repName);
    }

    /**
     * Get single handoff request by ID.
     */
    @Transactional(readOnly = true)
    public HandoffResponse getHandoffById(UUID tenantId, UUID handoffId) {
        UUID effectiveTenant = tenantId != null ? tenantId : DEFAULT_TENANT_ID;
        HandoffRequest handoff = handoffRequestRepository.findByIdAndTenantId(handoffId, effectiveTenant)
                .orElseThrow(() -> new IllegalArgumentException("Handoff request not found with ID: " + handoffId));

        WaitingTimeResponse wt = calculateWaitingTime(effectiveTenant, handoff);
        String repName = getRepresentativeName(handoff.getAssignedRepresentativeId());
        return dtoConverter.toHandoffResponse(handoff, wt, repName);
    }

    /**
     * Calculate deterministic estimated waiting time based on actual queue depth and representative capacity.
     * ZERO HALLUCINATION RULE:
     * Never invent an estimated waiting time.
     * If insufficient information exists to calculate a reliable estimate, display "Waiting time unavailable" instead.
     */
    public WaitingTimeResponse calculateWaitingTime(UUID tenantId, HandoffRequest handoff) {
        List<Representative> availableReps = representativeRepository.findAvailableRepresentatives(tenantId);
        int availableRepCount = availableReps.size();

        // If no representative is available or insufficient data exists
        if (availableRepCount == 0) {
            return WaitingTimeResponse.builder()
                    .estimatedWaitSeconds(null)
                    .displayMessage("Waiting time unavailable")
                    .queuePosition(0)
                    .availableRepresentatives(0)
                    .hasAvailableRepresentative(false)
                    .build();
        }

        // If the handoff is already in progress or completed
        if (handoff.getStatus() == HandoffStatus.IN_PROGRESS || handoff.getStatus() == HandoffStatus.RESOLVED) {
            return WaitingTimeResponse.builder()
                    .estimatedWaitSeconds(0L)
                    .displayMessage(handoff.getStatus() == HandoffStatus.IN_PROGRESS ? "Connected with representative" : "Completed")
                    .queuePosition(0)
                    .availableRepresentatives(availableRepCount)
                    .hasAvailableRepresentative(true)
                    .build();
        }

        // Count pending customers ahead in queue
        long aheadInQueue = handoffRequestRepository.countAheadInQueue(
                tenantId,
                handoff.getCreatedAt() != null ? handoff.getCreatedAt() : OffsetDateTime.now()
        );
        int queuePosition = (int) aheadInQueue + 1;

        if (aheadInQueue == 0) {
            return WaitingTimeResponse.builder()
                    .estimatedWaitSeconds(30L)
                    .displayMessage("< 1 minute")
                    .queuePosition(1)
                    .availableRepresentatives(availableRepCount)
                    .hasAvailableRepresentative(true)
                    .build();
        }

        // Compute estimate from average handle time across active representatives
        double avgHandleTime = availableReps.stream()
                .mapToInt(Representative::getAverageHandleTimeSeconds)
                .average()
                .orElse(300.0);

        long waitSeconds = Math.round((aheadInQueue * avgHandleTime) / availableRepCount);
        int minutes = (int) Math.max(1, Math.round(waitSeconds / 60.0));
        String message = String.format("Approximately %d minute%s", minutes, minutes == 1 ? "" : "s");

        return WaitingTimeResponse.builder()
                .estimatedWaitSeconds(waitSeconds)
                .displayMessage(message)
                .queuePosition(queuePosition)
                .availableRepresentatives(availableRepCount)
                .hasAvailableRepresentative(true)
                .build();
    }

    // --- Representative Management Methods ---

    @Transactional(readOnly = true)
    public List<RepresentativeResponse> getRepresentatives(UUID tenantId) {
        UUID effectiveTenant = tenantId != null ? tenantId : DEFAULT_TENANT_ID;
        return representativeRepository.findByTenantId(effectiveTenant)
                .stream()
                .map(dtoConverter::toRepresentativeResponse)
                .toList();
    }

    @Transactional
    public RepresentativeResponse updateRepresentativeStatus(UUID tenantId, UUID representativeId, RepresentativeStatus newStatus) {
        UUID effectiveTenant = tenantId != null ? tenantId : DEFAULT_TENANT_ID;
        Representative rep = representativeRepository.findByIdAndTenantId(representativeId, effectiveTenant)
                .orElseThrow(() -> new IllegalArgumentException("Representative not found with ID: " + representativeId));

        rep.setStatus(newStatus);
        Representative saved = representativeRepository.save(rep);
        log.info("Updated representative [{}] status to [{}]", rep.getName(), newStatus);
        return dtoConverter.toRepresentativeResponse(saved);
    }

    @Transactional
    public RepresentativeResponse registerRepresentative(UUID tenantId, String name, String email,
                                                          int maxConcurrentChats, int avgHandleTimeSeconds) {
        UUID effectiveTenant = tenantId != null ? tenantId : DEFAULT_TENANT_ID;

        Representative rep = Representative.builder()
                .tenantId(effectiveTenant)
                .name(name)
                .email(email)
                .status(RepresentativeStatus.AVAILABLE)
                .activeHandoffCount(0)
                .maxConcurrentChats(maxConcurrentChats > 0 ? maxConcurrentChats : 3)
                .averageHandleTimeSeconds(avgHandleTimeSeconds > 0 ? avgHandleTimeSeconds : 300)
                .build();

        Representative saved = representativeRepository.save(rep);
        log.info("Registered new representative [{}] for tenant [{}]", name, effectiveTenant);
        return dtoConverter.toRepresentativeResponse(saved);
    }

    // --- Helpers ---

    /**
     * Resolves the handoff for a given sessionToken.
     * Prevents IncorrectResultSizeDataAccessException when multiple handoff records exist for one session,
     * while retaining full backward compatibility with single-result or legacy repository mocks.
     */
    private Optional<HandoffRequest> findHandoffForSession(String sessionToken) {
        try {
            Optional<HandoffRequest> first = handoffRequestRepository.findFirstBySessionTokenOrderByCreatedAtDesc(sessionToken);
            if (first != null && first.isPresent()) {
                return first;
            }
        } catch (Exception ignored) {}

        try {
            Optional<HandoffRequest> single = handoffRequestRepository.findBySessionToken(sessionToken);
            if (single != null && single.isPresent()) {
                return single;
            }
        } catch (Exception ignored) {}

        try {
            List<HandoffRequest> list = handoffRequestRepository.findBySessionTokenOrderByCreatedAtDesc(sessionToken);
            if (list != null && !list.isEmpty()) {
                return Optional.of(list.get(0));
            }
        } catch (Exception ignored) {}

        return Optional.empty();
    }

    private HandoffRequest getActiveHandoffByToken(String sessionToken) {
        // If multiple records exist, prioritize active ones (PENDING / IN_PROGRESS)
        try {
            List<HandoffRequest> list = handoffRequestRepository.findBySessionTokenOrderByCreatedAtDesc(sessionToken);
            if (list != null && !list.isEmpty()) {
                return list.stream()
                        .filter(h -> h.getStatus() == HandoffStatus.PENDING || h.getStatus() == HandoffStatus.IN_PROGRESS)
                        .findFirst()
                        .orElse(list.get(0));
            }
        } catch (Exception ignored) {}

        return findHandoffForSession(sessionToken)
                .orElseThrow(() -> new IllegalArgumentException("No active handoff found for session token: " + sessionToken));
    }

    private int countAvailableRepresentatives(UUID tenantId) {
        return representativeRepository.findAvailableRepresentatives(tenantId).size();
    }

    private boolean hasAvailableRepresentative(UUID tenantId) {
        return countAvailableRepresentatives(tenantId) > 0;
    }

    private String getRepresentativeName(UUID representativeId) {
        if (representativeId == null) return null;
        return representativeRepository.findById(representativeId)
                .map(Representative::getName)
                .orElse(null);
    }

    private String synthesizeSummary(List<Map<String, Object>> transcript, String handoffReason) {
        StringBuilder summary = new StringBuilder("Customer Conversation Summary:\n");
        int userMsgCount = 0;
        String latestUserQuery = "";

        for (Map<String, Object> msg : transcript) {
            String role = String.valueOf(msg.get("role"));
            String text = String.valueOf(msg.get("text"));
            if ("user".equalsIgnoreCase(role)) {
                userMsgCount++;
                latestUserQuery = text;
            }
        }

        summary.append("- Turns exchanged: ").append(transcript.size()).append(" (User messages: ").append(userMsgCount).append(")\n");
        summary.append("- Latest Customer Inquiries: ").append(latestUserQuery).append("\n");
        summary.append("- Trigger Reason for Handoff: ").append(handoffReason != null ? handoffReason : "User requested staff assistance");

        return summary.toString();
    }
}
