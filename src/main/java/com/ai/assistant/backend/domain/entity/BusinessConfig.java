package com.ai.assistant.backend.domain.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "business_config")
public class BusinessConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "tenant_id", nullable = false, unique = true)
    private UUID tenantId;

    @Column(name = "business_name", nullable = false)
    private String businessName;

    @Column(name = "business_type")
    private String businessType = "GENERAL_SERVICES";

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "bookable_services", columnDefinition = "jsonb")
    private List<Map<String, Object>> bookableServices = new ArrayList<>();

    @Column(name = "phone_number")
    private String phoneNumber;

    @Column(nullable = false)
    private String timezone = "UTC";

    @Column(name = "opening_time", nullable = false)
    private LocalTime openingTime;

    @Column(name = "closing_time", nullable = false)
    private LocalTime closingTime;

    @Column(name = "slot_interval_minutes", nullable = false)
    private Integer slotIntervalMinutes = 30;

    @Column(name = "max_party_size", nullable = false)
    private Integer maxPartySize = 10;

    @Column(name = "max_days_in_advance", nullable = false)
    private Integer maxDaysInAdvance = 30;

    @Column(name = "policies_and_faq", columnDefinition = "TEXT")
    private String policiesAndFaq;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public BusinessConfig() {
    }

    public BusinessConfig(UUID id, UUID tenantId, String businessName, String businessType,
                          List<Map<String, Object>> bookableServices, String phoneNumber,
                          String timezone, LocalTime openingTime, LocalTime closingTime,
                          Integer slotIntervalMinutes, Integer maxPartySize, Integer maxDaysInAdvance,
                          String policiesAndFaq, OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        this.id = id;
        this.tenantId = tenantId;
        this.businessName = businessName;
        this.businessType = businessType != null ? businessType : "GENERAL_SERVICES";
        this.bookableServices = bookableServices != null ? bookableServices : new ArrayList<>();
        this.phoneNumber = phoneNumber;
        this.timezone = timezone != null ? timezone : "UTC";
        this.openingTime = openingTime;
        this.closingTime = closingTime;
        this.slotIntervalMinutes = slotIntervalMinutes != null ? slotIntervalMinutes : 30;
        this.maxPartySize = maxPartySize != null ? maxPartySize : 10;
        this.maxDaysInAdvance = maxDaysInAdvance != null ? maxDaysInAdvance : 30;
        this.policiesAndFaq = policiesAndFaq;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private UUID id;
        private UUID tenantId;
        private String businessName;
        private String businessType = "GENERAL_SERVICES";
        private List<Map<String, Object>> bookableServices = new ArrayList<>();
        private String phoneNumber;
        private String timezone = "UTC";
        private LocalTime openingTime;
        private LocalTime closingTime;
        private Integer slotIntervalMinutes = 30;
        private Integer maxPartySize = 10;
        private Integer maxDaysInAdvance = 30;
        private String policiesAndFaq;
        private OffsetDateTime createdAt;
        private OffsetDateTime updatedAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder tenantId(UUID tenantId) { this.tenantId = tenantId; return this; }
        public Builder businessName(String businessName) { this.businessName = businessName; return this; }
        public Builder businessType(String businessType) { this.businessType = businessType; return this; }
        public Builder bookableServices(List<Map<String, Object>> bookableServices) { this.bookableServices = bookableServices; return this; }
        public Builder phoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; return this; }
        public Builder timezone(String timezone) { this.timezone = timezone; return this; }
        public Builder openingTime(LocalTime openingTime) { this.openingTime = openingTime; return this; }
        public Builder closingTime(LocalTime closingTime) { this.closingTime = closingTime; return this; }
        public Builder slotIntervalMinutes(Integer slotIntervalMinutes) { this.slotIntervalMinutes = slotIntervalMinutes; return this; }
        public Builder maxPartySize(Integer maxPartySize) { this.maxPartySize = maxPartySize; return this; }
        public Builder maxDaysInAdvance(Integer maxDaysInAdvance) { this.maxDaysInAdvance = maxDaysInAdvance; return this; }
        public Builder policiesAndFaq(String policiesAndFaq) { this.policiesAndFaq = policiesAndFaq; return this; }
        public Builder createdAt(OffsetDateTime createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public BusinessConfig build() {
            return new BusinessConfig(id, tenantId, businessName, businessType, bookableServices,
                    phoneNumber, timezone, openingTime, closingTime, slotIntervalMinutes,
                    maxPartySize, maxDaysInAdvance, policiesAndFaq, createdAt, updatedAt);
        }
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getTenantId() { return tenantId; }
    public void setTenantId(UUID tenantId) { this.tenantId = tenantId; }

    public String getBusinessName() { return businessName; }
    public void setBusinessName(String businessName) { this.businessName = businessName; }

    public String getBusinessType() { return businessType; }
    public void setBusinessType(String businessType) { this.businessType = businessType; }

    public List<Map<String, Object>> getBookableServices() { return bookableServices; }
    public void setBookableServices(List<Map<String, Object>> bookableServices) { this.bookableServices = bookableServices; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }

    public LocalTime getOpeningTime() { return openingTime; }
    public void setOpeningTime(LocalTime openingTime) { this.openingTime = openingTime; }

    public LocalTime getClosingTime() { return closingTime; }
    public void setClosingTime(LocalTime closingTime) { this.closingTime = closingTime; }

    public Integer getSlotIntervalMinutes() { return slotIntervalMinutes; }
    public void setSlotIntervalMinutes(Integer slotIntervalMinutes) { this.slotIntervalMinutes = slotIntervalMinutes; }

    public Integer getMaxPartySize() { return maxPartySize; }
    public void setMaxPartySize(Integer maxPartySize) { this.maxPartySize = maxPartySize; }

    public Integer getMaxDaysInAdvance() { return maxDaysInAdvance; }
    public void setMaxDaysInAdvance(Integer maxDaysInAdvance) { this.maxDaysInAdvance = maxDaysInAdvance; }

    public String getPoliciesAndFaq() { return policiesAndFaq; }
    public void setPoliciesAndFaq(String policiesAndFaq) { this.policiesAndFaq = policiesAndFaq; }

    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }

    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
