package com.ai.assistant.backend.response;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.UUID;

public class WaitlistResponse {

    private UUID id;
    private UUID tenantId;
    private String customerName;
    private String customerPhone;
    private String customerEmail;
    private LocalDate requestedDate;
    private LocalTime requestedTime;
    private Integer partySize;
    private String status;
    private String notes;
    private OffsetDateTime createdAt;

    public WaitlistResponse() {}

    public WaitlistResponse(UUID id, UUID tenantId, String customerName, String customerPhone,
                            String customerEmail, LocalDate requestedDate, LocalTime requestedTime,
                            Integer partySize, String status, String notes, OffsetDateTime createdAt) {
        this.id = id;
        this.tenantId = tenantId;
        this.customerName = customerName;
        this.customerPhone = customerPhone;
        this.customerEmail = customerEmail;
        this.requestedDate = requestedDate;
        this.requestedTime = requestedTime;
        this.partySize = partySize;
        this.status = status;
        this.notes = notes;
        this.createdAt = createdAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    // Standard getters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }

    public String getCustomerEmail() { return customerEmail; }
    public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }

    public LocalDate getRequestedDate() { return requestedDate; }
    public void setRequestedDate(LocalDate requestedDate) { this.requestedDate = requestedDate; }

    public LocalTime getRequestedTime() { return requestedTime; }
    public void setRequestedTime(LocalTime requestedTime) { this.requestedTime = requestedTime; }

    public Integer getPartySize() { return partySize; }
    public void setPartySize(Integer partySize) { this.partySize = partySize; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    // Record-style accessors
    public UUID id() { return id; }
    public UUID tenantId() { return tenantId; }
    public String customerName() { return customerName; }
    public String customerPhone() { return customerPhone; }
    public String customerEmail() { return customerEmail; }
    public LocalDate requestedDate() { return requestedDate; }
    public LocalTime requestedTime() { return requestedTime; }
    public Integer partySize() { return partySize; }
    public String status() { return status; }
    public String notes() { return notes; }
    public OffsetDateTime createdAt() { return createdAt; }

    public static class Builder {
        private UUID id;
        private UUID tenantId;
        private String customerName;
        private String customerPhone;
        private String customerEmail;
        private LocalDate requestedDate;
        private LocalTime requestedTime;
        private Integer partySize;
        private String status;
        private String notes;
        private OffsetDateTime createdAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
        public Builder customerName(String customerName) { this.customerName = customerName; return this; }
        public Builder customerPhone(String customerPhone) { this.customerPhone = customerPhone; return this; }
        public Builder customerEmail(String customerEmail) { this.customerEmail = customerEmail; return this; }
        public Builder requestedDate(LocalDate requestedDate) { this.requestedDate = requestedDate; return this; }
        public Builder requestedTime(LocalTime requestedTime) { this.requestedTime = requestedTime; return this; }
        public Builder partySize(Integer partySize) { this.partySize = partySize; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder notes(String notes) { this.notes = notes; return this; }
        public Builder createdAt(OffsetDateTime createdAt) { this.createdAt = createdAt; return this; }

        public WaitlistResponse build() {
            return new WaitlistResponse(id, tenantId, customerName, customerPhone, customerEmail, requestedDate, requestedTime, partySize, status, notes, createdAt);
        }
    }
}
