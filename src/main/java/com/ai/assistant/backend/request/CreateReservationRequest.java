package com.ai.assistant.backend.request;

import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record CreateReservationRequest(
        UUID tenantId,

        @NotBlank(message = "Customer name is required")
        @Size(max = 120, message = "Name must not exceed 120 characters")
        String customerName,

        @NotBlank(message = "Customer phone number is required")
        String customerPhone,

        @Email(message = "Invalid email format")
        String customerEmail,

        @NotNull(message = "Reservation date is required")
        @FutureOrPresent(message = "Reservation date cannot be in the past")
        LocalDate reservationDate,

        @NotNull(message = "Reservation time is required")
        LocalTime reservationTime,

        @Min(value = 1, message = "Party size must be at least 1")
        Integer partySize,

        String serviceName,
        String staffMember,
        String resourceName,
        String specialNotes
) {
    public CreateReservationRequest(UUID tenantId, String customerName, String customerPhone, String customerEmail,
                                  LocalDate reservationDate, LocalTime reservationTime, Integer partySize, String specialNotes) {
        this(tenantId, customerName, customerPhone, customerEmail, reservationDate, reservationTime, partySize, null, null, null, specialNotes);
    }

    public static Builder builder() {
        return new Builder();
    }

    public UUID getTenantId() { return tenantId; }
    public String getCustomerName() { return customerName; }
    public String getCustomerPhone() { return customerPhone; }
    public String getCustomerEmail() { return customerEmail; }
    public LocalDate getReservationDate() { return reservationDate; }
    public LocalTime getReservationTime() { return reservationTime; }
    public Integer getPartySize() { return partySize != null ? partySize : 1; }
    public String getServiceName() { return serviceName; }
    public String getStaffMember() { return staffMember; }
    public String getResourceName() { return resourceName; }
    public String getSpecialNotes() { return specialNotes; }

    public static class Builder {
        private UUID tenantId;
        private String customerName;
        private String customerPhone;
        private String customerEmail;
        private LocalDate reservationDate;
        private LocalTime reservationTime;
        private Integer partySize = 1;
        private String serviceName;
        private String staffMember;
        private String resourceName;
        private String specialNotes;

        public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
        public Builder customerName(String customerName) { this.customerName = customerName; return this; }
        public Builder customerPhone(String customerPhone) { this.customerPhone = customerPhone; return this; }
        public Builder customerEmail(String customerEmail) { this.customerEmail = customerEmail; return this; }
        public Builder reservationDate(LocalDate reservationDate) { this.reservationDate = reservationDate; return this; }
        public Builder reservationTime(LocalTime reservationTime) { this.reservationTime = reservationTime; return this; }
        public Builder partySize(Integer partySize) { this.partySize = partySize; return this; }
        public Builder serviceName(String serviceName) { this.serviceName = serviceName; return this; }
        public Builder staffMember(String staffMember) { this.staffMember = staffMember; return this; }
        public Builder resourceName(String resourceName) { this.resourceName = resourceName; return this; }
        public Builder specialNotes(String specialNotes) { this.specialNotes = specialNotes; return this; }

        public CreateReservationRequest build() {
            return new CreateReservationRequest(tenantId, customerName, customerPhone, customerEmail,
                    reservationDate, reservationTime, partySize, serviceName, staffMember, resourceName, specialNotes);
        }
    }
}
