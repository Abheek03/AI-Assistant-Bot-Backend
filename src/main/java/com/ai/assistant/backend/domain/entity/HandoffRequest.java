package com.ai.assistant.backend.domain.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.*;

@Entity
@Table(name = "handoff_requests")
public class HandoffRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "session_id")
    private UUID sessionId;

    @Column(name = "session_token", nullable = false)
    private String sessionToken;

    @Column(name = "customer_name")
    private String customerName;

    @Column(name = "customer_phone")
    private String customerPhone;

    @Enumerated(EnumType.STRING)
    @Column(name = "customer_choice", nullable = false)
    private CustomerChoice customerChoice = CustomerChoice.WAITING;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private HandoffStatus status = HandoffStatus.PENDING;

    @Column(nullable = false)
    private int priority = 1;

    @Column(nullable = false)
    private String reason;

    @Column(name = "customer_original_request", columnDefinition = "text")
    private String customerOriginalRequest;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "reservation_details", columnDefinition = "jsonb")
    private Map<String, Object> reservationDetails = new HashMap<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "actions_attempted", columnDefinition = "jsonb")
    private List<String> actionsAttempted = new ArrayList<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "unresolved_questions", columnDefinition = "jsonb")
    private List<String> unresolvedQuestions = new ArrayList<>();

    @Column(name = "ai_summary", columnDefinition = "text")
    private String aiSummary;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<Map<String, Object>> transcript = new ArrayList<>();

    @Column(name = "assigned_representative_id")
    private UUID assignedRepresentativeId;

    @Column(name = "assigned_at")
    private OffsetDateTime assignedAt;

    @Column(name = "resolved_at")
    private OffsetDateTime resolvedAt;

    @Column(name = "internal_notes", columnDefinition = "text")
    private String internalNotes;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public HandoffRequest() {
    }

    public HandoffRequest(UUID id, UUID tenantId, UUID sessionId, String sessionToken,
                          String customerName, String customerPhone, CustomerChoice customerChoice,
                          HandoffStatus status, int priority, String reason, String customerOriginalRequest,
                          Map<String, Object> reservationDetails, List<String> actionsAttempted,
                          List<String> unresolvedQuestions, String aiSummary, List<Map<String, Object>> transcript,
                          UUID assignedRepresentativeId, OffsetDateTime assignedAt, OffsetDateTime resolvedAt,
                          String internalNotes, Long version, OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        this.id = id;
        this.tenantId = tenantId;
        this.sessionId = sessionId;
        this.sessionToken = sessionToken;
        this.customerName = customerName;
        this.customerPhone = customerPhone;
        this.customerChoice = customerChoice != null ? customerChoice : CustomerChoice.WAITING;
        this.status = status != null ? status : HandoffStatus.PENDING;
        this.priority = priority > 0 ? priority : 1;
        this.reason = reason;
        this.customerOriginalRequest = customerOriginalRequest;
        this.reservationDetails = reservationDetails != null ? reservationDetails : new HashMap<>();
        this.actionsAttempted = actionsAttempted != null ? actionsAttempted : new ArrayList<>();
        this.unresolvedQuestions = unresolvedQuestions != null ? unresolvedQuestions : new ArrayList<>();
        this.aiSummary = aiSummary;
        this.transcript = transcript != null ? transcript : new ArrayList<>();
        this.assignedRepresentativeId = assignedRepresentativeId;
        this.assignedAt = assignedAt;
        this.resolvedAt = resolvedAt;
        this.internalNotes = internalNotes;
        this.version = version != null ? version : 0L;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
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
        private CustomerChoice customerChoice = CustomerChoice.WAITING;
        private HandoffStatus status = HandoffStatus.PENDING;
        private int priority = 1;
        private String reason;
        private String customerOriginalRequest;
        private Map<String, Object> reservationDetails = new HashMap<>();
        private List<String> actionsAttempted = new ArrayList<>();
        private List<String> unresolvedQuestions = new ArrayList<>();
        private String aiSummary;
        private List<Map<String, Object>> transcript = new ArrayList<>();
        private UUID assignedRepresentativeId;
        private OffsetDateTime assignedAt;
        private OffsetDateTime resolvedAt;
        private String internalNotes;
        private Long version = 0L;
        private OffsetDateTime createdAt;
        private OffsetDateTime updatedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
        public Builder sessionId(UUID sessionId) { this.sessionId = sessionId; return this; }
        public Builder sessionToken(String sessionToken) { this.sessionToken = sessionToken; return this; }
        public Builder customerName(String customerName) { this.customerName = customerName; return this; }
        public Builder customerPhone(String customerPhone) { this.customerPhone = customerPhone; return this; }
        public Builder customerChoice(CustomerChoice customerChoice) { this.customerChoice = customerChoice; return this; }
        public Builder status(HandoffStatus status) { this.status = status; return this; }
        public Builder priority(int priority) { this.priority = priority; return this; }
        public Builder reason(String reason) { this.reason = reason; return this; }
        public Builder customerOriginalRequest(String request) { this.customerOriginalRequest = request; return this; }
        public Builder reservationDetails(Map<String, Object> details) { this.reservationDetails = details; return this; }
        public Builder actionsAttempted(List<String> actions) { this.actionsAttempted = actions; return this; }
        public Builder unresolvedQuestions(List<String> questions) { this.unresolvedQuestions = questions; return this; }
        public Builder aiSummary(String aiSummary) { this.aiSummary = aiSummary; return this; }
        public Builder transcript(List<Map<String, Object>> transcript) { this.transcript = transcript; return this; }
        public Builder assignedRepresentativeId(UUID repId) { this.assignedRepresentativeId = repId; return this; }
        public Builder assignedAt(OffsetDateTime assignedAt) { this.assignedAt = assignedAt; return this; }
        public Builder resolvedAt(OffsetDateTime resolvedAt) { this.resolvedAt = resolvedAt; return this; }
        public Builder internalNotes(String internalNotes) { this.internalNotes = internalNotes; return this; }
        public Builder version(Long version) { this.version = version; return this; }
        public Builder createdAt(OffsetDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public HandoffRequest build() {
            return new HandoffRequest(id, tenantId, sessionId, sessionToken, customerName, customerPhone,
                    customerChoice, status, priority, reason, customerOriginalRequest, reservationDetails,
                    actionsAttempted, unresolvedQuestions, aiSummary, transcript, assignedRepresentativeId,
                    assignedAt, resolvedAt, internalNotes, version, createdAt, updatedAt);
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

    public CustomerChoice getCustomerChoice() { return customerChoice; }
    public void setCustomerChoice(CustomerChoice customerChoice) { this.customerChoice = customerChoice; }

    public HandoffStatus getStatus() { return status; }
    public void setStatus(HandoffStatus status) { this.status = status; }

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

    public OffsetDateTime getAssignedAt() { return assignedAt; }
    public void setAssignedAt(OffsetDateTime assignedAt) { this.assignedAt = assignedAt; }

    public OffsetDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(OffsetDateTime resolvedAt) { this.resolvedAt = resolvedAt; }

    public String getInternalNotes() { return internalNotes; }
    public void setInternalNotes(String internalNotes) { this.internalNotes = internalNotes; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }

    public enum CustomerChoice {
        WAITING,
        CALLBACK_REQUESTED,
        CANCELLED,
        CONNECTED
    }

    public enum HandoffStatus {
        PENDING,
        ASSIGNED,
        IN_PROGRESS,
        RESOLVED,
        CANCELLED
    }
}
