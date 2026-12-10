package com.ai.assistant.backend.request;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;

import java.time.LocalDate;
import java.time.LocalTime;

public record UpdateReservationRequest(
        @FutureOrPresent(message = "Reservation date cannot be in the past")
        LocalDate reservationDate,

        LocalTime reservationTime,

        @Min(value = 1, message = "Party size must be at least 1")
        Integer partySize,

        String serviceName,
        String staffMember,
        String resourceName,
        String customerName,
        String customerPhone,
        String customerEmail,
        String specialNotes
) {
    public UpdateReservationRequest(LocalDate reservationDate, LocalTime reservationTime, Integer partySize, String specialNotes) {
        this(reservationDate, reservationTime, partySize, null, null, null, null, null, null, specialNotes);
    }

    public static Builder builder() {
        return new Builder();
    }

    public LocalDate getReservationDate() { return reservationDate; }
    public LocalTime getReservationTime() { return reservationTime; }
    public Integer getPartySize() { return partySize; }
    public String getServiceName() { return serviceName; }
    public String getStaffMember() { return staffMember; }
    public String getResourceName() { return resourceName; }
    public String getCustomerName() { return customerName; }
    public String getCustomerPhone() { return customerPhone; }
    public String getCustomerEmail() { return customerEmail; }
    public String getSpecialNotes() { return specialNotes; }

    public static class Builder {
        private LocalDate reservationDate;
        private LocalTime reservationTime;
        private Integer partySize;
        private String serviceName;
        private String staffMember;
        private String resourceName;
        private String customerName;
        private String customerPhone;
        private String customerEmail;
        private String specialNotes;

        public Builder reservationDate(LocalDate reservationDate) { this.reservationDate = reservationDate; return this; }
        public Builder reservationTime(LocalTime reservationTime) { this.reservationTime = reservationTime; return this; }
        public Builder partySize(Integer partySize) { this.partySize = partySize; return this; }
        public Builder serviceName(String serviceName) { this.serviceName = serviceName; return this; }
        public Builder staffMember(String staffMember) { this.staffMember = staffMember; return this; }
        public Builder resourceName(String resourceName) { this.resourceName = resourceName; return this; }
        public Builder customerName(String customerName) { this.customerName = customerName; return this; }
        public Builder customerPhone(String customerPhone) { this.customerPhone = customerPhone; return this; }
        public Builder customerEmail(String customerEmail) { this.customerEmail = customerEmail; return this; }
        public Builder specialNotes(String specialNotes) { this.specialNotes = specialNotes; return this; }

        public UpdateReservationRequest build() {
            return new UpdateReservationRequest(reservationDate, reservationTime, partySize,
                    serviceName, staffMember, resourceName, customerName, customerPhone, customerEmail, specialNotes);
        }
    }
}
