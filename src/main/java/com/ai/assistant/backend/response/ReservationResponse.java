package com.ai.assistant.backend.response;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.UUID;

public class ReservationResponse {

    private UUID id;
    private UUID tenantId;
    private String confirmationCode;
    private String customerName;
    private String customerPhone;
    private String customerEmail;
    private LocalDate reservationDate;
    private LocalTime reservationTime;
    private Integer partySize;
    private String serviceName;
    private String staffMember;
    private String resourceName;
    private String status;
    private String specialNotes;
    private OffsetDateTime createdAt;

    public ReservationResponse() {}

    public ReservationResponse(UUID id, UUID tenantId, String confirmationCode, String customerName,
                               String customerPhone, String customerEmail, LocalDate reservationDate,
                               LocalTime reservationTime, Integer partySize, String serviceName,
                               String staffMember, String resourceName, String status,
                               String specialNotes, OffsetDateTime createdAt) {
        this.id = id;
        this.tenantId = tenantId;
        this.confirmationCode = confirmationCode;
        this.customerName = customerName;
        this.customerPhone = customerPhone;
        this.customerEmail = customerEmail;
        this.reservationDate = reservationDate;
        this.reservationTime = reservationTime;
        this.partySize = partySize != null ? partySize : 1;
        this.serviceName = serviceName;
        this.staffMember = staffMember;
        this.resourceName = resourceName;
        this.status = status;
        this.specialNotes = specialNotes;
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

    public String getConfirmationCode() { return confirmationCode; }
    public void setConfirmationCode(String confirmationCode) { this.confirmationCode = confirmationCode; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }

    public String getCustomerEmail() { return customerEmail; }
    public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }

    public LocalDate getReservationDate() { return reservationDate; }
    public void setReservationDate(LocalDate reservationDate) { this.reservationDate = reservationDate; }

    public LocalTime getReservationTime() { return reservationTime; }
    public void setReservationTime(LocalTime reservationTime) { this.reservationTime = reservationTime; }

    public Integer getPartySize() { return partySize; }
    public void setPartySize(Integer partySize) { this.partySize = partySize; }

    public String getServiceName() { return serviceName; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }

    public String getStaffMember() { return staffMember; }
    public void setStaffMember(String staffMember) { this.staffMember = staffMember; }

    public String getResourceName() { return resourceName; }
    public void setResourceName(String resourceName) { this.resourceName = resourceName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getSpecialNotes() { return specialNotes; }
    public void setSpecialNotes(String specialNotes) { this.specialNotes = specialNotes; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    // Record-style accessor aliases for test/client convenience
    public UUID id() { return id; }
    public UUID tenantId() { return tenantId; }
    public String confirmationCode() { return confirmationCode; }
    public String customerName() { return customerName; }
    public String customerPhone() { return customerPhone; }
    public String customerEmail() { return customerEmail; }
    public LocalDate reservationDate() { return reservationDate; }
    public LocalTime reservationTime() { return reservationTime; }
    public Integer partySize() { return partySize; }
    public String serviceName() { return serviceName; }
    public String staffMember() { return staffMember; }
    public String resourceName() { return resourceName; }
    public String status() { return status; }
    public String specialNotes() { return specialNotes; }
    public OffsetDateTime createdAt() { return createdAt; }

    public static class Builder {
        private UUID id;
        private UUID tenantId;
        private String confirmationCode;
        private String customerName;
        private String customerPhone;
        private String customerEmail;
        private LocalDate reservationDate;
        private LocalTime reservationTime;
        private Integer partySize = 1;
        private String serviceName;
        private String staffMember;
        private String resourceName;
        private String status;
        private String specialNotes;
        private OffsetDateTime createdAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
        public Builder confirmationCode(String confirmationCode) { this.confirmationCode = confirmationCode; return this; }
        public Builder customerName(String customerName) { this.customerName = customerName; return this; }
        public Builder customerPhone(String customerPhone) { this.customerPhone = customerPhone; return this; }
        public Builder customerEmail(String customerEmail) { this.customerEmail = customerEmail; return this; }
        public Builder reservationDate(LocalDate reservationDate) { this.reservationDate = reservationDate; return this; }
        public Builder reservationTime(LocalTime reservationTime) { this.reservationTime = reservationTime; return this; }
        public Builder partySize(Integer partySize) { this.partySize = partySize; return this; }
        public Builder serviceName(String serviceName) { this.serviceName = serviceName; return this; }
        public Builder staffMember(String staffMember) { this.staffMember = staffMember; return this; }
        public Builder resourceName(String resourceName) { this.resourceName = resourceName; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder specialNotes(String specialNotes) { this.specialNotes = specialNotes; return this; }
        public Builder createdAt(OffsetDateTime createdAt) { this.createdAt = createdAt; return this; }

        public ReservationResponse build() {
            return new ReservationResponse(id, tenantId, confirmationCode, customerName, customerPhone,
                    customerEmail, reservationDate, reservationTime, partySize, serviceName,
                    staffMember, resourceName, status, specialNotes, createdAt);
        }
    }
}
