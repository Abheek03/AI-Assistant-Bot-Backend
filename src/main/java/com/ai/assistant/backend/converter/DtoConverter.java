package com.ai.assistant.backend.converter;

import com.ai.assistant.backend.domain.entity.BusinessConfig;
import com.ai.assistant.backend.domain.entity.CallSession;
import com.ai.assistant.backend.domain.entity.Reservation;
import com.ai.assistant.backend.domain.entity.Waitlist;
import com.ai.assistant.backend.response.BusinessConfigResponse;
import com.ai.assistant.backend.response.CallSessionResponse;
import com.ai.assistant.backend.response.ReservationResponse;
import com.ai.assistant.backend.response.WaitlistResponse;
import org.springframework.stereotype.Component;

@Component
public class DtoConverter {

    public ReservationResponse toReservationResponse(Reservation r) {
        if (r == null) return null;
        return ReservationResponse.builder()
                .id(r.getId())
                .tenantId(r.getTenantId())
                .confirmationCode(r.getConfirmationCode())
                .customerName(r.getCustomerName())
                .customerPhone(r.getCustomerPhone())
                .customerEmail(r.getCustomerEmail())
                .reservationDate(r.getReservationDate())
                .reservationTime(r.getReservationTime())
                .partySize(r.getPartySize())
                .serviceName(r.getServiceName())
                .staffMember(r.getStaffMember())
                .resourceName(r.getResourceName())
                .status(r.getStatus().name())
                .specialNotes(r.getSpecialNotes())
                .createdAt(r.getCreatedAt())
                .build();
    }

    public WaitlistResponse toWaitlistResponse(Waitlist w) {
        if (w == null) return null;
        return WaitlistResponse.builder()
                .id(w.getId())
                .tenantId(w.getTenantId())
                .customerName(w.getCustomerName())
                .customerPhone(w.getCustomerPhone())
                .customerEmail(w.getCustomerEmail())
                .requestedDate(w.getRequestedDate())
                .requestedTime(w.getRequestedTime())
                .partySize(w.getPartySize())
                .status(w.getStatus().name())
                .notes(w.getNotes())
                .createdAt(w.getCreatedAt())
                .build();
    }

    public BusinessConfigResponse toBusinessConfigResponse(BusinessConfig b) {
        if (b == null) return null;
        return BusinessConfigResponse.builder()
                .id(b.getId())
                .tenantId(b.getTenantId())
                .businessName(b.getBusinessName())
                .businessType(b.getBusinessType())
                .bookableServices(b.getBookableServices())
                .phoneNumber(b.getPhoneNumber())
                .timezone(b.getTimezone())
                .openingTime(b.getOpeningTime())
                .closingTime(b.getClosingTime())
                .slotIntervalMinutes(b.getSlotIntervalMinutes())
                .maxPartySize(b.getMaxPartySize())
                .maxDaysInAdvance(b.getMaxDaysInAdvance())
                .policiesAndFaq(b.getPoliciesAndFaq())
                .build();
    }

    public CallSessionResponse toCallSessionResponse(CallSession s) {
        if (s == null) return null;
        return CallSessionResponse.builder()
                .id(s.getId())
                .tenantId(s.getTenantId())
                .sessionToken(s.getSessionToken())
                .callerPhone(s.getCallerPhone())
                .channel(s.getChannel().name())
                .status(s.getStatus().name())
                .transcript(s.getTranscript())
                .intent(s.getIntent())
                .handoffReason(s.getHandoffReason())
                .createdAt(s.getCreatedAt())
                .build();
    }

    public com.ai.assistant.backend.response.RepresentativeResponse toRepresentativeResponse(com.ai.assistant.backend.domain.entity.Representative rep) {
        if (rep == null) return null;
        return com.ai.assistant.backend.response.RepresentativeResponse.builder()
                .id(rep.getId())
                .tenantId(rep.getTenantId())
                .name(rep.getName())
                .email(rep.getEmail())
                .status(rep.getStatus().name())
                .activeHandoffCount(rep.getActiveHandoffCount())
                .maxConcurrentChats(rep.getMaxConcurrentChats())
                .averageHandleTimeSeconds(rep.getAverageHandleTimeSeconds())
                .createdAt(rep.getCreatedAt())
                .updatedAt(rep.getUpdatedAt())
                .build();
    }

    public com.ai.assistant.backend.response.HandoffResponse toHandoffResponse(
            com.ai.assistant.backend.domain.entity.HandoffRequest h,
            com.ai.assistant.backend.response.WaitingTimeResponse waitingTime,
            String repName) {
        if (h == null) return null;
        return com.ai.assistant.backend.response.HandoffResponse.builder()
                .id(h.getId())
                .tenantId(h.getTenantId())
                .sessionId(h.getSessionId())
                .sessionToken(h.getSessionToken())
                .customerName(h.getCustomerName())
                .customerPhone(h.getCustomerPhone())
                .customerChoice(h.getCustomerChoice().name())
                .status(h.getStatus().name())
                .priority(h.getPriority())
                .reason(h.getReason())
                .customerOriginalRequest(h.getCustomerOriginalRequest())
                .reservationDetails(h.getReservationDetails())
                .actionsAttempted(h.getActionsAttempted())
                .unresolvedQuestions(h.getUnresolvedQuestions())
                .aiSummary(h.getAiSummary())
                .transcript(h.getTranscript())
                .assignedRepresentativeId(h.getAssignedRepresentativeId())
                .assignedRepresentativeName(repName)
                .assignedAt(h.getAssignedAt())
                .resolvedAt(h.getResolvedAt())
                .internalNotes(h.getInternalNotes())
                .createdAt(h.getCreatedAt())
                .updatedAt(h.getUpdatedAt())
                .waitingTime(waitingTime)
                .build();
    }
}
