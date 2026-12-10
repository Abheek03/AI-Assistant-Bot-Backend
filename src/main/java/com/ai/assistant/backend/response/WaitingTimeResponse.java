package com.ai.assistant.backend.response;

public class WaitingTimeResponse {

    private Long estimatedWaitSeconds;
    private String displayMessage;
    private int queuePosition;
    private int availableRepresentatives;
    private boolean hasAvailableRepresentative;

    public WaitingTimeResponse() {}

    public WaitingTimeResponse(Long estimatedWaitSeconds, String displayMessage, int queuePosition,
                               int availableRepresentatives, boolean hasAvailableRepresentative) {
        this.estimatedWaitSeconds = estimatedWaitSeconds;
        this.displayMessage = displayMessage;
        this.queuePosition = queuePosition;
        this.availableRepresentatives = availableRepresentatives;
        this.hasAvailableRepresentative = hasAvailableRepresentative;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long estimatedWaitSeconds;
        private String displayMessage;
        private int queuePosition;
        private int availableRepresentatives;
        private boolean hasAvailableRepresentative;

        public Builder estimatedWaitSeconds(Long seconds) { this.estimatedWaitSeconds = seconds; return this; }
        public Builder displayMessage(String message) { this.displayMessage = message; return this; }
        public Builder queuePosition(int position) { this.queuePosition = position; return this; }
        public Builder availableRepresentatives(int count) { this.availableRepresentatives = count; return this; }
        public Builder hasAvailableRepresentative(boolean available) { this.hasAvailableRepresentative = available; return this; }

        public WaitingTimeResponse build() {
            return new WaitingTimeResponse(estimatedWaitSeconds, displayMessage, queuePosition,
                    availableRepresentatives, hasAvailableRepresentative);
        }
    }

    public Long getEstimatedWaitSeconds() { return estimatedWaitSeconds; }
    public void setEstimatedWaitSeconds(Long estimatedWaitSeconds) { this.estimatedWaitSeconds = estimatedWaitSeconds; }

    public String getDisplayMessage() { return displayMessage; }
    public void setDisplayMessage(String displayMessage) { this.displayMessage = displayMessage; }

    public int getQueuePosition() { return queuePosition; }
    public void setQueuePosition(int queuePosition) { this.queuePosition = queuePosition; }

    public int getAvailableRepresentatives() { return availableRepresentatives; }
    public void setAvailableRepresentatives(int availableRepresentatives) { this.availableRepresentatives = availableRepresentatives; }

    public boolean isHasAvailableRepresentative() { return hasAvailableRepresentative; }
    public void setHasAvailableRepresentative(boolean hasAvailableRepresentative) { this.hasAvailableRepresentative = hasAvailableRepresentative; }
}
