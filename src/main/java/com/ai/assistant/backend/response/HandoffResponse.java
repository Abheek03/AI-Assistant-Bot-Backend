package com.ai.assistant.backend.response;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class HandoffResponse {

    private UUID id;
    private UUID tenantId;
    private UUID sessionId;
    private String sessionToken;
    private String customerName;
    private String customerPhone;
    private String customerChoice;
    private String status;
    private int priority;
    private String reason;
    private String customerOriginalRequest;
    private Map<String, Object> reservationDetails;
    private List<String> actionsAttempted;
    private List<String> unresolvedQuestions;
    private String aiSummary;
    private List<Map<String, Object>> transcript;
    private UUID assignedRepresentativeId;
    private String assignedRepresentativeName;
    private OffsetDateTime assignedAt;
    private OffsetDateTime resolvedAt;
    private String internalNotes;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private WaitingTimeResponse waitingTime;

    public HandoffResponse() {}

    public HandoffResponse(UUID id, UUID tenantId, UUID sessionId, String sessionToken,
                           String customerName, String customerPhone, String customerChoice,
                           String status, int priority, String reason, String customerOriginalRequest,
                           Map<String, Object> reservationDetails, List<String> actionsAttempted,
                           List<String> unresolvedQuestions, String aiSummary, List<Map<String, Object>> transcript,
                           UUID assignedRepresentativeId, String assignedRepresentativeName,
                           OffsetDateTime assignedAt, OffsetDateTime resolvedAt, String internalNotes,
                           OffsetDateTime createdAt, OffsetDateTime updatedAt, WaitingTimeResponse waitingTime) {
        this.id = id;
        this.tenantId = tenantId;
        this.sessionId = sessionId;
        this.sessionToken = sessionToken;
        this.customerName = customerName;
        this.customerPhone = customerPhone;
        this.customerChoice = customerChoice;
        this.status = status;
        this.priority = priority;
        this.reason = reason;
        this.customerOriginalRequest = customerOriginalRequest;
        this.reservationDetails = reservationDetails;
        this.actionsAttempted = actionsAttempted;
        this.unresolvedQuestions = unresolvedQuestions;
        this.aiSummary = aiSummary;
        this.transcript = transcript;
        this.assignedRepresentativeId = assignedRepresentativeId;
        this.assignedRepresentativeName = assignedRepresentativeName;
        this.assignedAt = assignedAt;
        this.resolvedAt = resolvedAt;
        this.internalNotes = internalNotes;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.waitingTime = waitingTime;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private UUID tenantId;
        private UUID sessionId;
        private String sessionToken;
        private String customerName;
        private String customerPhone;
        private String customerChoice;
        private String status;
        private int priority;
        private String reason;
        private String customerOriginalRequest;
        private Map<String, Object> reservationDetails;
        private List<String> actionsAttempted;
        private List<String> unresolvedQuestions;
        private String aiSummary;
        private List<Map<String, Object>> transcript;
        private UUID assignedRepresentativeId;
        private String assignedRepresentativeName;
        private OffsetDateTime assignedAt;
        private OffsetDateTime resolvedAt;
        private String internalNotes;
        private OffsetDateTime createdAt;
        private OffsetDateTime updatedAt;
        private WaitingTimeResponse waitingTime;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
        public Builder sessionId(UUID sessionId) { this.sessionId = sessionId; return this; }
        public Builder sessionToken(String sessionToken) { this.sessionToken = sessionToken; return this; }
        public Builder customerName(String customerName) { this.customerName = customerName; return this; }
        public Builder customerPhone(String customerPhone) { this.customerPhone = customerPhone; return this; }
        public Builder customerChoice(String customerChoice) { this.customerChoice = customerChoice; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder priority(int priority) { this.priority = priority; return this; }
        public Builder reason(String reason) { this.reason = reason; return this; }
        public Builder customerOriginalRequest(String request) { this.customerOriginalRequest = request; return this; }
        public Builder reservationDetails(Map<String, Object> details) { this.reservationDetails = details; return this; }
        public Builder actionsAttempted(List<String> actions) { this.actionsAttempted = actions; return this; }
        public Builder unresolvedQuestions(List<String> questions) { this.unresolvedQuestions = questions; return this; }
        public Builder aiSummary(String aiSummary) { this.aiSummary = aiSummary; return this; }
        public Builder transcript(List<Map<String, Object>> transcript) { this.transcript = transcript; return this; }
        public Builder assignedRepresentativeId(UUID repId) { this.assignedRepresentativeId = repId; return this; }
        public Builder assignedRepresentativeName(String name) { this.assignedRepresentativeName = name; return this; }
        public Builder assignedAt(OffsetDateTime assignedAt) { this.assignedAt = assignedAt; return this; }
        public Builder resolvedAt(OffsetDateTime resolvedAt) { this.resolvedAt = resolvedAt; return this; }
        public Builder internalNotes(String notes) { this.internalNotes = notes; return this; }
        public Builder createdAt(OffsetDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; return this; }
        public Builder waitingTime(WaitingTimeResponse waitingTime) { this.waitingTime = waitingTime; return this; }

        public HandoffResponse build() {
            return new HandoffResponse(id, tenantId, sessionId, sessionToken, customerName, customerPhone,
                    customerChoice, status, priority, reason, customerOriginalRequest, reservationDetails,
                    actionsAttempted, unresolvedQuestions, aiSummary, transcript, assignedRepresentativeId,
                    assignedRepresentativeName, assignedAt, resolvedAt, internalNotes, createdAt, updatedAt, waitingTime);
        }
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public UUID getSessionId() { return sessionId; }
    public void setSessionId(UUID sessionId) { this.sessionId = sessionId; }

    public String getSessionToken() { return sessionToken; }
    public void setSessionToken(String sessionToken) { this.sessionToken = sessionToken; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }

    public String getCustomerChoice() { return customerChoice; }
    public void setCustomerChoice(String customerChoice) { this.customerChoice = customerChoice; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getPriority() { return priority; }
    public void setPriority(int priority) { this.priority = priority; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getCustomerOriginalRequest() { return customerOriginalRequest; }
    public void setCustomerOriginalRequest(String customerOriginalRequest) { this.customerOriginalRequest = customerOriginalRequest; }

    public Map<String, Object> getReservationDetails() { return reservationDetails; }
    public void setReservationDetails(Map<String, Object> reservationDetails) { this.reservationDetails = reservationDetails; }

    public List<String> getActionsAttempted() { return actionsAttempted; }
    public void setActionsAttempted(List<String> actionsAttempted) { this.actionsAttempted = actionsAttempted; }

    public List<String> getUnresolvedQuestions() { return unresolvedQuestions; }
    public void setUnresolvedQuestions(List<String> unresolvedQuestions) { this.unresolvedQuestions = unresolvedQuestions; }

    public String getAiSummary() { return aiSummary; }
    public void setAiSummary(String aiSummary) { this.aiSummary = aiSummary; }

    public List<Map<String, Object>> getTranscript() { return transcript; }
    public void setTranscript(List<Map<String, Object>> transcript) { this.transcript = transcript; }

    public UUID getAssignedRepresentativeId() { return assignedRepresentativeId; }
    public void setAssignedRepresentativeId(UUID assignedRepresentativeId) { this.assignedRepresentativeId = assignedRepresentativeId; }

    public String getAssignedRepresentativeName() { return assignedRepresentativeName; }
    public void setAssignedRepresentativeName(String assignedRepresentativeName) { this.assignedRepresentativeName = assignedRepresentativeName; }

    public OffsetDateTime getAssignedAt() { return assignedAt; }
    public void setAssignedAt(OffsetDateTime assignedAt) { this.assignedAt = assignedAt; }

    public OffsetDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(OffsetDateTime resolvedAt) { this.resolvedAt = resolvedAt; }

    public String getInternalNotes() { return internalNotes; }
    public void setInternalNotes(String internalNotes) { this.internalNotes = internalNotes; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }

    public WaitingTimeResponse getWaitingTime() { return waitingTime; }
    public void setWaitingTime(WaitingTimeResponse waitingTime) { this.waitingTime = waitingTime; }
}
