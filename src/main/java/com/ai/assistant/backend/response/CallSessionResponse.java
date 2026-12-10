package com.ai.assistant.backend.response;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class CallSessionResponse {

    private UUID id;
    private UUID tenantId;
    private String sessionToken;
    private String callerPhone;
    private String channel;
    private String status;
    private List<Map<String, Object>> transcript;
    private String intent;
    private String handoffReason;
    private OffsetDateTime createdAt;

    public CallSessionResponse() {}

    public CallSessionResponse(UUID id, UUID tenantId, String sessionToken, String callerPhone,
                               String channel, String status, List<Map<String, Object>> transcript,
                               String intent, String handoffReason, OffsetDateTime createdAt) {
        this.id = id;
        this.tenantId = tenantId;
        this.sessionToken = sessionToken;
        this.callerPhone = callerPhone;
        this.channel = channel;
        this.status = status;
        this.transcript = transcript;
        this.intent = intent;
        this.handoffReason = handoffReason;
        this.createdAt = createdAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID id() { return id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }
    public UUID tenantId() { return tenantId; }

    public String getSessionToken() { return sessionToken; }
    public void setSessionToken(String sessionToken) { this.sessionToken = sessionToken; }
    public String sessionToken() { return sessionToken; }

    public String getCallerPhone() { return callerPhone; }
    public void setCallerPhone(String callerPhone) { this.callerPhone = callerPhone; }
    public String callerPhone() { return callerPhone; }

    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public String channel() { return channel; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String status() { return status; }

    public List<Map<String, Object>> getTranscript() { return transcript; }
    public void setTranscript(List<Map<String, Object>> transcript) { this.transcript = transcript; }
    public List<Map<String, Object>> transcript() { return transcript; }

    public String getIntent() { return intent; }
    public void setIntent(String intent) { this.intent = intent; }
    public String intent() { return intent; }

    public String getHandoffReason() { return handoffReason; }
    public void setHandoffReason(String handoffReason) { this.handoffReason = handoffReason; }
    public String handoffReason() { return handoffReason; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime createdAt() { return createdAt; }

    public static class Builder {
        private UUID id;
        private UUID tenantId;
        private String sessionToken;
        private String callerPhone;
        private String channel;
        private String status;
        private List<Map<String, Object>> transcript;
        private String intent;
        private String handoffReason;
        private OffsetDateTime createdAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
        public Builder sessionToken(String sessionToken) { this.sessionToken = sessionToken; return this; }
        public Builder callerPhone(String callerPhone) { this.callerPhone = callerPhone; return this; }
        public Builder channel(String channel) { this.channel = channel; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder transcript(List<Map<String, Object>> transcript) { this.transcript = transcript; return this; }
        public Builder intent(String intent) { this.intent = intent; return this; }
        public Builder handoffReason(String handoffReason) { this.handoffReason = handoffReason; return this; }
        public Builder createdAt(OffsetDateTime createdAt) { this.createdAt = createdAt; return this; }

        public CallSessionResponse build() {
            return new CallSessionResponse(id, tenantId, sessionToken, callerPhone, channel, status, transcript, intent, handoffReason, createdAt);
        }
    }
}
