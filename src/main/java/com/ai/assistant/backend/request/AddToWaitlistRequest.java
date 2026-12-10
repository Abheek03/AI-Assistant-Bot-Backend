package com.ai.assistant.backend.request;

import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record AddToWaitlistRequest(
        UUID tenantId,

        @NotBlank(message = "Customer name is required")
        String customerName,

        @NotBlank(message = "Customer phone number is required")
        String customerPhone,

        @Email(message = "Invalid email format")
        String customerEmail,

        @NotNull(message = "Requested date is required")
        @FutureOrPresent(message = "Requested date cannot be in the past")
        LocalDate requestedDate,

        @NotNull(message = "Requested time is required")
        LocalTime requestedTime,

        @NotNull(message = "Party size is required")
        @Min(value = 1, message = "Party size must be at least 1")
        Integer partySize,

        String notes
) {
    public static Builder builder() {
        return new Builder();
    }

    // Java bean getter aliases for Jackson / legacy callers
    public UUID getTenantId() { return tenantId; }
    public String getCustomerName() { return customerName; }
    public String getCustomerPhone() { return customerPhone; }
    public String getCustomerEmail() { return customerEmail; }
    public LocalDate getRequestedDate() { return requestedDate; }
    public LocalTime getRequestedTime() { return requestedTime; }
    public Integer getPartySize() { return partySize; }
    public String getNotes() { return notes; }

    public static class Builder {
        private UUID tenantId;
        private String customerName;
        private String customerPhone;
        private String customerEmail;
        private LocalDate requestedDate;
        private LocalTime requestedTime;
        private Integer partySize;
        private String notes;

        public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
        public Builder customerName(String customerName) { this.customerName = customerName; return this; }
        public Builder customerPhone(String customerPhone) { this.customerPhone = customerPhone; return this; }
        public Builder customerEmail(String customerEmail) { this.customerEmail = customerEmail; return this; }
        public Builder requestedDate(LocalDate requestedDate) { this.requestedDate = requestedDate; return this; }
        public Builder requestedTime(LocalTime requestedTime) { this.requestedTime = requestedTime; return this; }
        public Builder partySize(Integer partySize) { this.partySize = partySize; return this; }
        public Builder notes(String notes) { this.notes = notes; return this; }

        public AddToWaitlistRequest build() {
            return new AddToWaitlistRequest(tenantId, customerName, customerPhone, customerEmail, requestedDate, requestedTime, partySize, notes);
        }
    }
}