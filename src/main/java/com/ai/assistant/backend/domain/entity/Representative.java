package com.ai.assistant.backend.domain.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "representatives")
public class Representative {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RepresentativeStatus status = RepresentativeStatus.AVAILABLE;

    @Column(name = "active_handoff_count", nullable = false)
    private int activeHandoffCount = 0;

    @Column(name = "max_concurrent_chats", nullable = false)
    private int maxConcurrentChats = 3;

    @Column(name = "average_handle_time_seconds", nullable = false)
    private int averageHandleTimeSeconds = 300;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public Representative() {
    }

    public Representative(UUID id, UUID tenantId, String name, String email, RepresentativeStatus status,
                          int activeHandoffCount, int maxConcurrentChats, int averageHandleTimeSeconds,
                          OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        this.id = id;
        this.tenantId = tenantId;
        this.name = name;
        this.email = email;
        this.status = status != null ? status : RepresentativeStatus.AVAILABLE;
        this.activeHandoffCount = activeHandoffCount;
        this.maxConcurrentChats = maxConcurrentChats > 0 ? maxConcurrentChats : 3;
        this.averageHandleTimeSeconds = averageHandleTimeSeconds > 0 ? averageHandleTimeSeconds : 300;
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
        private RepresentativeStatus status = RepresentativeStatus.AVAILABLE;
        private int activeHandoffCount = 0;
        private int maxConcurrentChats = 3;
        private int averageHandleTimeSeconds = 300;
        private OffsetDateTime createdAt;
        private OffsetDateTime updatedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
        public Builder name(String name) { this.name = name; return this; }
        public Builder email(String email) { this.email = email; return this; }
        public Builder status(RepresentativeStatus status) { this.status = status; return this; }
        public Builder activeHandoffCount(int activeHandoffCount) { this.activeHandoffCount = activeHandoffCount; return this; }
        public Builder maxConcurrentChats(int maxConcurrentChats) { this.maxConcurrentChats = maxConcurrentChats; return this; }
        public Builder averageHandleTimeSeconds(int averageHandleTimeSeconds) { this.averageHandleTimeSeconds = averageHandleTimeSeconds; return this; }
        public Builder createdAt(OffsetDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public Representative build() {
            return new Representative(id, tenantId, name, email, status, activeHandoffCount,
                    maxConcurrentChats, averageHandleTimeSeconds, createdAt, updatedAt);
        }
    }

    public boolean canAcceptHandoff() {
        return (status == RepresentativeStatus.AVAILABLE || status == RepresentativeStatus.BUSY)
                && activeHandoffCount < maxConcurrentChats;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public RepresentativeStatus getStatus() { return status; }
    public void setStatus(RepresentativeStatus status) { this.status = status; }

    public int getActiveHandoffCount() { return activeHandoffCount; }
    public void setActiveHandoffCount(int activeHandoffCount) { this.activeHandoffCount = Math.max(0, activeHandoffCount); }

    public int getMaxConcurrentChats() { return maxConcurrentChats; }
    public void setMaxConcurrentChats(int maxConcurrentChats) { this.maxConcurrentChats = maxConcurrentChats; }

    public int getAverageHandleTimeSeconds() { return averageHandleTimeSeconds; }
    public void setAverageHandleTimeSeconds(int averageHandleTimeSeconds) { this.averageHandleTimeSeconds = averageHandleTimeSeconds; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }

    public enum RepresentativeStatus {
        AVAILABLE,
        BUSY,
        OFFLINE
    }
}
