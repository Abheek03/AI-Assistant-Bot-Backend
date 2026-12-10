package com.ai.assistant.backend.response;

import java.time.OffsetDateTime;
import java.util.UUID;

public class RepresentativeResponse {

    private UUID id;
    private UUID tenantId;
    private String name;
    private String email;
    private String status;
    private int activeHandoffCount;
    private int maxConcurrentChats;
    private int averageHandleTimeSeconds;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;

    public RepresentativeResponse() {}

    public RepresentativeResponse(UUID id, UUID tenantId, String name, String email, String status,
                                  int activeHandoffCount, int maxConcurrentChats, int averageHandleTimeSeconds,
                                  OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        this.id = id;
        this.tenantId = tenantId;
        this.name = name;
        this.email = email;
        this.status = status;
        this.activeHandoffCount = activeHandoffCount;
        this.maxConcurrentChats = maxConcurrentChats;
        this.averageHandleTimeSeconds = averageHandleTimeSeconds;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private UUID tenantId;
        private String name;
        private String email;
        private String status;
        private int activeHandoffCount;
        private int maxConcurrentChats;
        private int averageHandleTimeSeconds;
        private OffsetDateTime createdAt;
        private OffsetDateTime updatedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
        public Builder name(String name) { this.name = name; return this; }
        public Builder email(String email) { this.email = email; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder activeHandoffCount(int count) { this.activeHandoffCount = count; return this; }
        public Builder maxConcurrentChats(int max) { this.maxConcurrentChats = max; return this; }
        public Builder averageHandleTimeSeconds(int seconds) { this.averageHandleTimeSeconds = seconds; return this; }
        public Builder createdAt(OffsetDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public RepresentativeResponse build() {
            return new RepresentativeResponse(id, tenantId, name, email, status,
                    activeHandoffCount, maxConcurrentChats, averageHandleTimeSeconds, createdAt, updatedAt);
        }
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getActiveHandoffCount() { return activeHandoffCount; }
    public void setActiveHandoffCount(int activeHandoffCount) { this.activeHandoffCount = activeHandoffCount; }

    public int getMaxConcurrentChats() { return maxConcurrentChats; }
    public void setMaxConcurrentChats(int maxConcurrentChats) { this.maxConcurrentChats = maxConcurrentChats; }

    public int getAverageHandleTimeSeconds() { return averageHandleTimeSeconds; }
    public void setAverageHandleTimeSeconds(int averageHandleTimeSeconds) { this.averageHandleTimeSeconds = averageHandleTimeSeconds; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
