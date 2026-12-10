package com.ai.assistant.backend.response;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class AvailabilityResponse {

    private boolean available;
    private LocalDate date;
    private LocalTime requestedTime;
    private Integer partySize;
    private List<SlotInfo> availableSlots;
    private List<LocalTime> alternativeTimes;
    private boolean waitlistSuggested;
    private String message;

    public AvailabilityResponse() {}

    public AvailabilityResponse(boolean available, LocalDate date, LocalTime requestedTime,
                                Integer partySize, List<SlotInfo> availableSlots,
                                List<LocalTime> alternativeTimes, boolean waitlistSuggested) {
        this(available, date, requestedTime, partySize, availableSlots, alternativeTimes, waitlistSuggested, null);
    }

    public AvailabilityResponse(boolean available, LocalDate date, LocalTime requestedTime,
                                Integer partySize, List<SlotInfo> availableSlots,
                                List<LocalTime> alternativeTimes, boolean waitlistSuggested,
                                String message) {
        this.available = available;
        this.date = date;
        this.requestedTime = requestedTime;
        this.partySize = partySize;
        this.availableSlots = availableSlots;
        this.alternativeTimes = alternativeTimes;
        this.waitlistSuggested = waitlistSuggested;
        this.message = message != null ? message : (available ? "Requested slot is available." : "Requested slot is unavailable.");
    }

    public static Builder builder() {
        return new Builder();
    }

    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
    public boolean available() { return available; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public LocalDate date() { return date; }

    public LocalDate getRequestedDate() { return date; }

    public LocalTime getRequestedTime() { return requestedTime; }
    public void setRequestedTime(LocalTime requestedTime) { this.requestedTime = requestedTime; }
    public LocalTime requestedTime() { return requestedTime; }

    public Integer getPartySize() { return partySize; }
    public void setPartySize(Integer partySize) { this.partySize = partySize; }
    public Integer partySize() { return partySize; }

    public List<SlotInfo> getAvailableSlots() { return availableSlots; }
    public void setAvailableSlots(List<SlotInfo> availableSlots) { this.availableSlots = availableSlots; }
    public List<SlotInfo> availableSlots() { return availableSlots; }

    public List<LocalTime> getSuggestedAlternativeTimes() { return alternativeTimes; }
    public List<LocalTime> getAlternativeTimes() { return alternativeTimes; }
    public void setAlternativeTimes(List<LocalTime> alternativeTimes) { this.alternativeTimes = alternativeTimes; }
    public List<LocalTime> alternativeTimes() { return alternativeTimes; }

    public boolean isWaitlistSuggested() { return waitlistSuggested; }
    public void setWaitlistSuggested(boolean waitlistSuggested) { this.waitlistSuggested = waitlistSuggested; }
    public boolean waitlistSuggested() { return waitlistSuggested; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String message() { return message; }

    public static class SlotInfo {
        private LocalTime startTime;
        private LocalTime endTime;
        private int remainingCapacity;

        public SlotInfo() {}

        public SlotInfo(LocalTime startTime, LocalTime endTime, int remainingCapacity) {
            this.startTime = startTime;
            this.endTime = endTime;
            this.remainingCapacity = remainingCapacity;
        }

        public LocalTime getStartTime() { return startTime; }
        public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
        public LocalTime startTime() { return startTime; }

        public LocalTime getEndTime() { return endTime; }
        public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
        public LocalTime endTime() { return endTime; }

        public int getRemainingCapacity() { return remainingCapacity; }
        public void setRemainingCapacity(int remainingCapacity) { this.remainingCapacity = remainingCapacity; }
        public int remainingCapacity() { return remainingCapacity; }
    }

    public static class Builder {
        private boolean available;
        private LocalDate date;
        private LocalTime requestedTime;
        private Integer partySize;
        private List<SlotInfo> availableSlots;
        private List<LocalTime> alternativeTimes;
        private boolean waitlistSuggested;
        private String message;

        public Builder available(boolean available) { this.available = available; return this; }
        public Builder date(LocalDate date) { this.date = date; return this; }
        public Builder requestedTime(LocalTime requestedTime) { this.requestedTime = requestedTime; return this; }
        public Builder partySize(Integer partySize) { this.partySize = partySize; return this; }
        public Builder availableSlots(List<SlotInfo> availableSlots) { this.availableSlots = availableSlots; return this; }
        public Builder alternativeTimes(List<LocalTime> alternativeTimes) { this.alternativeTimes = alternativeTimes; return this; }
        public Builder waitlistSuggested(boolean waitlistSuggested) { this.waitlistSuggested = waitlistSuggested; return this; }
        public Builder message(String message) { this.message = message; return this; }

        public AvailabilityResponse build() {
            return new AvailabilityResponse(available, date, requestedTime, partySize, availableSlots, alternativeTimes, waitlistSuggested, message);
        }
    }
}
