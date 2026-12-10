package com.ai.assistant.backend.service;

import com.ai.assistant.backend.converter.DtoConverter;
import com.ai.assistant.backend.domain.entity.CallSession;
import com.ai.assistant.backend.repository.CallSessionRepository;
import com.ai.assistant.backend.response.CallSessionResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class CallSessionService {

    private static final Logger log = LoggerFactory.getLogger(CallSessionService.class);
    public static final UUID DEFAULT_TENANT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private final CallSessionRepository callSessionRepository;
    private final DashboardNotifier dashboardNotifier;
    private final DtoConverter dtoConverter;

    public CallSessionService(CallSessionRepository callSessionRepository,
                              DashboardNotifier dashboardNotifier,
                              DtoConverter dtoConverter) {
        this.callSessionRepository = callSessionRepository;
        this.dashboardNotifier = dashboardNotifier;
        this.dtoConverter = dtoConverter;
    }

    @Transactional
    public CallSessionResponse createSession(UUID tenantId, String callerPhone, CallSession.ChannelType channel) {
        UUID effectiveTenant = tenantId != null ? tenantId : DEFAULT_TENANT_ID;
        String token = "sess-" + UUID.randomUUID();

        CallSession session = CallSession.builder()
                .tenantId(effectiveTenant)
                .sessionToken(token)
                .callerPhone(callerPhone)
                .channel(channel != null ? channel : CallSession.ChannelType.BROWSER_VOICE)
                .status(CallSession.CallStatus.ACTIVE)
                .transcript(new ArrayList<>())
                .build();

        CallSession saved = callSessionRepository.save(session);
        CallSessionResponse response = dtoConverter.toCallSessionResponse(saved);
        dashboardNotifier.notifyCallSessionUpdated(response);
        return response;
    }

    @Transactional
    public void appendTranscriptMessage(String sessionToken, String role, String text) {
        callSessionRepository.findBySessionToken(sessionToken).ifPresent(session -> {
            List<Map<String, Object>> transcript = new ArrayList<>(session.getTranscript() != null ? session.getTranscript() : List.of());
            transcript.add(Map.of(
                    "role", role,
                    "text", text,
                    "time", System.currentTimeMillis()
            ));
            session.setTranscript(transcript);
            callSessionRepository.save(session);
        });
    }

    @Transactional
    public void markHandoff(String sessionToken, String reason) {
        recordHandoff(sessionToken, reason);
    }

    @Transactional
    public void recordHandoff(String sessionToken, String reason) {
        callSessionRepository.findBySessionToken(sessionToken).ifPresent(session -> {
            session.setStatus(CallSession.CallStatus.TRANSFERRED_HANDOFF);
            session.setHandoffReason(reason);
            CallSession saved = callSessionRepository.save(session);
            dashboardNotifier.notifyCallSessionUpdated(dtoConverter.toCallSessionResponse(saved));
        });
    }

    @Transactional
    public void linkReservation(String sessionToken, UUID reservationId) {
        callSessionRepository.findBySessionToken(sessionToken).ifPresent(session -> {
            session.setIntent("RESERVATION_CONFIRMED: " + reservationId);
            callSessionRepository.save(session);
        });
    }

    @Transactional(readOnly = true)
    public List<CallSessionResponse> getRecentSessions(UUID tenantId) {
        UUID effectiveTenant = tenantId != null ? tenantId : DEFAULT_TENANT_ID;
        return callSessionRepository.findByTenantIdOrderByCreatedAtDesc(effectiveTenant)
                .stream()
                .map(dtoConverter::toCallSessionResponse)
                .toList();
    }
}