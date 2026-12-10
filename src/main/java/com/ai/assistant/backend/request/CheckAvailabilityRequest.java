package com.ai.assistant.backend.request;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record CheckAvailabilityRequest(
        UUID tenantId,

        @NotNull(message = "Date is required")
        @FutureOrPresent(message = "Date cannot be in the past")
        LocalDate date,

        LocalTime preferredTime,

        @NotNull(message = "Party size is required")
        @Min(value = 1, message = "Party size must be at least 1")
        Integer partySize
) {
    public static Builder builder() {
        return new Builder();
    }

    public UUID getTenantId() { return tenantId; }
    public LocalDate getDate() { return date; }
    public LocalTime getPreferredTime() { return preferredTime; }
    public Integer getPartySize() { return partySize; }

    public static class Builder {
        private UUID tenantId;
        private LocalDate date;
        private LocalTime preferredTime;
        private Integer partySize;

        public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
        public Builder date(LocalDate date) { this.date = date; return this; }
        public Builder preferredTime(LocalTime preferredTime) { this.preferredTime = preferredTime; return this; }
        public Builder partySize(Integer partySize) { this.partySize = partySize; return this; }

        public CheckAvailabilityRequest build() {
            return new CheckAvailabilityRequest(tenantId, date, preferredTime, partySize);
        }
    }
}