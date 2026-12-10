package com.ai.assistant.backend.response;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class BusinessConfigResponse {

    private UUID id;
    private UUID tenantId;
    private String businessName;
    private String businessType;
    private List<Map<String, Object>> bookableServices;
    private String phoneNumber;
    private String timezone;
    private LocalTime openingTime;
    private LocalTime closingTime;
    private Integer slotIntervalMinutes;
    private Integer maxPartySize;
    private Integer maxDaysInAdvance;
    private String policiesAndFaq;

    public BusinessConfigResponse() {}

    public BusinessConfigResponse(UUID id, UUID tenantId, String businessName, String businessType,
                                  List<Map<String, Object>> bookableServices, String phoneNumber,
                                  String timezone, LocalTime openingTime, LocalTime closingTime,
                                  Integer slotIntervalMinutes, Integer maxPartySize, Integer maxDaysInAdvance,
                                  String policiesAndFaq) {
        this.id = id;
        this.tenantId = tenantId;
        this.businessName = businessName;
        this.businessType = businessType != null ? businessType : "GENERAL_SERVICES";
        this.bookableServices = bookableServices != null ? bookableServices : new ArrayList<>();
        this.phoneNumber = phoneNumber;
        this.timezone = timezone;
        this.openingTime = openingTime;
        this.closingTime = closingTime;
        this.slotIntervalMinutes = slotIntervalMinutes;
        this.maxPartySize = maxPartySize;
        this.maxDaysInAdvance = maxDaysInAdvance;
        this.policiesAndFaq = policiesAndFaq;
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

    public String getBusinessName() { return businessName; }
    public void setBusinessName(String businessName) { this.businessName = businessName; }
    public String businessName() { return businessName; }

    public String getBusinessType() { return businessType; }
    public void setBusinessType(String businessType) { this.businessType = businessType; }
    public String businessType() { return businessType; }

    public List<Map<String, Object>> getBookableServices() { return bookableServices; }
    public void setBookableServices(List<Map<String, Object>> bookableServices) { this.bookableServices = bookableServices; }
    public List<Map<String, Object>> bookableServices() { return bookableServices; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
    public String phoneNumber() { return phoneNumber; }

    public String getPhone() { return phoneNumber; }

    public String getAddress() { return "123 Main Street"; }

    public String getCuisineType() { return "Contemporary Continental"; }

    public String getOpeningHours() {
        return (openingTime != null ? openingTime.toString() : "11:00") + " - " + (closingTime != null ? closingTime.toString() : "22:00");
    }

    public String getFaqData() { return policiesAndFaq; }

    public int getCancellationPolicyHours() { return 2; }

    public String getTimezone() { return timezone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }
    public String timezone() { return timezone; }

    public LocalTime getOpeningTime() { return openingTime; }
    public void setOpeningTime(LocalTime openingTime) { this.openingTime = openingTime; }
    public LocalTime openingTime() { return openingTime; }

    public LocalTime getClosingTime() { return closingTime; }
    public void setClosingTime(LocalTime closingTime) { this.closingTime = closingTime; }
    public LocalTime closingTime() { return closingTime; }

    public Integer getSlotIntervalMinutes() { return slotIntervalMinutes; }
    public void setSlotIntervalMinutes(Integer slotIntervalMinutes) { this.slotIntervalMinutes = slotIntervalMinutes; }
    public Integer slotIntervalMinutes() { return slotIntervalMinutes; }

    public Integer getMaxPartySize() { return maxPartySize; }
    public void setMaxPartySize(Integer maxPartySize) { this.maxPartySize = maxPartySize; }
    public Integer maxPartySize() { return maxPartySize; }

    public Integer getMaxDaysInAdvance() { return maxDaysInAdvance; }
    public void setMaxDaysInAdvance(Integer maxDaysInAdvance) { this.maxDaysInAdvance = maxDaysInAdvance; }
    public Integer maxDaysInAdvance() { return maxDaysInAdvance; }

    public String getPoliciesAndFaq() { return policiesAndFaq; }
    public void setPoliciesAndFaq(String policiesAndFaq) { this.policiesAndFaq = policiesAndFaq; }
    public String policiesAndFaq() { return policiesAndFaq; }

    public static class Builder {
        private UUID id;
        private UUID tenantId;
        private String businessName;
        private String businessType = "GENERAL_SERVICES";
        private List<Map<String, Object>> bookableServices = new ArrayList<>();
        private String phoneNumber;
        private String timezone;
        private LocalTime openingTime;
        private LocalTime closingTime;
        private Integer slotIntervalMinutes;
        private Integer maxPartySize;
        private Integer maxDaysInAdvance;
        private String policiesAndFaq;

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

        public BusinessConfigResponse build() {
            return new BusinessConfigResponse(id, tenantId, businessName, businessType, bookableServices, phoneNumber, timezone, openingTime, closingTime, slotIntervalMinutes, maxPartySize, maxDaysInAdvance, policiesAndFaq);
        }
    }
}
