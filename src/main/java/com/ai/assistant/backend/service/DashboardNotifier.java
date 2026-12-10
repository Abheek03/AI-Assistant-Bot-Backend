package com.ai.assistant.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;

@Service
public class DashboardNotifier {

    private static final Logger log = LoggerFactory.getLogger(DashboardNotifier.class);

    private final SimpMessagingTemplate messagingTemplate;

    public DashboardNotifier(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void notifyReservationCreated(Object payload) {
        broadcast("RESERVATION_CREATED", payload);
    }

    public void notifyReservationUpdated(Object payload) {
        broadcast("RESERVATION_UPDATED", payload);
    }

    public void notifyReservationCancelled(Object payload) {
        broadcast("RESERVATION_CANCELLED", payload);
    }

    public void notifyWaitlistUpdated(Object payload) {
        broadcast("WAITLIST_UPDATED", payload);
    }

    public void notifyCallSessionUpdated(Object payload) {
        broadcast("CALL_SESSION_UPDATED", payload);
    }

    public void notifyHandoffCreated(Object payload) {
        broadcast("HANDOFF_CREATED", payload);
    }

    public void notifyHandoffUpdated(Object payload) {
        broadcast("HANDOFF_UPDATED", payload);
    }

    public void notifyCustomerHandoff(String sessionToken, Object payload) {
        Map<String, Object> message = Map.of(
                "type", "HANDOFF_STATUS_CHANGE",
                "timestamp", Instant.now().toString(),
                "data", payload
        );
        log.info("Notifying customer session [{}] on /topic/handoff.{}", sessionToken, sessionToken);
        messagingTemplate.convertAndSend("/topic/handoff." + sessionToken, (Object) message);
    }

    private void broadcast(String eventType, Object payload) {
        Map<String, Object> message = Map.of(
                "type", eventType,
                "timestamp", Instant.now().toString(),
                "data", payload
        );
        log.info("Broadcasting realtime event [{}] to /topic/dashboard", eventType);
        messagingTemplate.convertAndSend("/topic/dashboard", (Object) message);
    }
}