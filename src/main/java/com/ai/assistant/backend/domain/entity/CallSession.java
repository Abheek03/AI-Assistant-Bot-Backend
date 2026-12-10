package com.ai.assistant.backend.domain.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "call_sessions")
public class CallSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "session_token", nullable = false, unique = true)
    private String sessionToken;

    @Column(name = "caller_phone")
    private String callerPhone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ChannelType channel = ChannelType.BROWSER_VOICE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CallStatus status = CallStatus.ACTIVE;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<Map<String, Object>> transcript = new ArrayList<>();

    private String intent;

    @Column(name = "handoff_reason")
    private String handoffReason;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public CallSession() {
    }

    public CallSession(UUID id, UUID tenantId, String sessionToken, String callerPhone,
                       ChannelType channel, CallStatus status, List<Map<String, Object>> transcript,
                       String intent, String handoffReason, OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        this.id = id;
        this.tenantId = tenantId;
        this.sessionToken = sessionToken;
        this.callerPhone = callerPhone;
        this.channel = channel != null ? channel : ChannelType.BROWSER_VOICE;
        this.status = status != null ? status : CallStatus.ACTIVE;
        this.transcript = transcript != null ? transcript : new ArrayList<>();
        this.intent = intent;
        this.handoffReason = handoffReason;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private UUID tenantId;
        private String sessionToken;
        private String callerPhone;
        private ChannelType channel = ChannelType.BROWSER_VOICE;
        private CallStatus status = CallStatus.ACTIVE;
        private List<Map<String, Object>> transcript = new ArrayList<>();
        private String intent;
        private String handoffReason;
        private OffsetDateTime createdAt;
        private OffsetDateTime updatedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
        public Builder sessionToken(String sessionToken) { this.sessionToken = sessionToken; return this; }
        public Builder callerPhone(String callerPhone) { this.callerPhone = callerPhone; return this; }
        public Builder channel(ChannelType channel) { this.channel = channel; return this; }
        public Builder status(CallStatus status) { this.status = status; return this; }
        public Builder transcript(List<Map<String, Object>> transcript) { this.transcript = transcript; return this; }
        public Builder intent(String intent) { this.intent = intent; return this; }
        public Builder handoffReason(String handoffReason) { this.handoffReason = handoffReason; return this; }
        public Builder createdAt(OffsetDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public CallSession build() {
            return new CallSession(id, tenantId, sessionToken, callerPhone, channel, status,
                    transcript, intent, handoffReason, createdAt, updatedAt);
        }
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public String getSessionToken() { return sessionToken; }
    public void setSessionToken(String sessionToken) { this.sessionToken = sessionToken; }

    public String getCallerPhone() { return callerPhone; }
    public void setCallerPhone(String callerPhone) { this.callerPhone = callerPhone; }

    public ChannelType getChannel() { return channel; }
    public void setChannel(ChannelType channel) { this.channel = channel; }

    public CallStatus getStatus() { return status; }
    public void setStatus(CallStatus status) { this.status = status; }

    public List<Map<String, Object>> getTranscript() { return transcript; }
    public void setTranscript(List<Map<String, Object>> transcript) { this.transcript = transcript; }

    public String getIntent() { return intent; }
    public void setIntent(String intent) { this.intent = intent; }

    public String getHandoffReason() { return handoffReason; }
    public void setHandoffReason(String handoffReason) { this.handoffReason = handoffReason; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }

    public enum ChannelType {
        BROWSER_VOICE,
        PHONE_TWILIO,
        WEB_CHAT,
        WHATSAPP
    }

    public enum CallStatus {
        ACTIVE,
        COMPLETED,
        TRANSFERRED_HANDOFF,
        FAILED
    }
}
