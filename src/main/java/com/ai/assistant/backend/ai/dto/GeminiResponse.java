package com.ai.assistant.backend.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class GeminiResponse {

    private List<Candidate> candidates;

    public GeminiResponse() {}

    public GeminiResponse(List<Candidate> candidates) {
        this.candidates = candidates;
    }

    public List<Candidate> getCandidates() {
        return candidates;
    }

    public void setCandidates(List<Candidate> candidates) {
        this.candidates = candidates;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Candidate {
        private GeminiRequest.Content content;
        private String finishReason;

        public Candidate() {}

        public Candidate(GeminiRequest.Content content, String finishReason) {
            this.content = content;
            this.finishReason = finishReason;
        }

        public GeminiRequest.Content getContent() {
            return content;
        }

        public void setContent(GeminiRequest.Content content) {
            this.content = content;
        }

        public String getFinishReason() {
            return finishReason;
        }

        public void setFinishReason(String finishReason) {
            this.finishReason = finishReason;
        }
    }
}