package com.ai.assistant.backend.ai;

import com.ai.assistant.backend.request.AddToWaitlistRequest;
import com.ai.assistant.backend.request.CheckAvailabilityRequest;
import com.ai.assistant.backend.request.CreateReservationRequest;
import com.ai.assistant.backend.request.UpdateReservationRequest;
import com.ai.assistant.backend.response.AvailabilityResponse;
import com.ai.assistant.backend.response.BusinessConfigResponse;
import com.ai.assistant.backend.response.ReservationResponse;
import com.ai.assistant.backend.response.WaitlistResponse;
import com.ai.assistant.backend.service.AvailabilityService;
import com.ai.assistant.backend.service.BusinessConfigService;
import com.ai.assistant.backend.service.CallSessionService;
import com.ai.assistant.backend.service.HandoffService;
import com.ai.assistant.backend.service.ReservationService;
import com.ai.assistant.backend.service.WaitlistService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class ToolExecutor {

    private static final Logger log = LoggerFactory.getLogger(ToolExecutor.class);

    private final AvailabilityService availabilityService;
    private final ReservationService reservationService;
    private final WaitlistService waitlistService;
    private final BusinessConfigService businessConfigService;
    private final CallSessionService callSessionService;
    private final HandoffService handoffService;

    public ToolExecutor(AvailabilityService availabilityService,
                        ReservationService reservationService,
                        WaitlistService waitlistService,
                        BusinessConfigService businessConfigService,
                        CallSessionService callSessionService) {
        this(availabilityService, reservationService, waitlistService, businessConfigService, callSessionService, null);
    }

    @Autowired
    public ToolExecutor(AvailabilityService availabilityService,
                        ReservationService reservationService,
                        WaitlistService waitlistService,
                        BusinessConfigService businessConfigService,
                        CallSessionService callSessionService,
                        @Autowired(required = false) HandoffService handoffService) {
        this.availabilityService = availabilityService;
        this.reservationService = reservationService;
        this.waitlistService = waitlistService;
        this.businessConfigService = businessConfigService;
        this.callSessionService = callSessionService;
        this.handoffService = handoffService;
    }

    public Map<String, Object> execute(String toolName, Map<String, Object> args, UUID tenantId, String sessionToken) {
        log.info("Executing AI tool [{}] with args {}", toolName, args);
        Map<String, Object> result = new HashMap<>();

        try {
            switch (toolName) {
                case "discover_services" -> {
                    BusinessConfigResponse config = businessConfigService.getConfig(tenantId);
                    result.put("status", "SUCCESS");
                    result.put("businessName", config.getBusinessName());
                    result.put("businessType", config.getBusinessType());
                    result.put("bookableServices", config.getBookableServices());
                }

                case "check_availability" -> {
                    LocalDate date = LocalDate.parse(args.get("date").toString());
                    LocalTime time = args.containsKey("time") && args.get("time") != null
                            ? LocalTime.parse(args.get("time").toString())
                            : null;
                    Integer partySize = args.containsKey("partySize") && args.get("partySize") != null
                            ? Integer.parseInt(args.get("partySize").toString())
                            : null;

                    AvailabilityResponse resp = availabilityService.checkAvailability(
                            new CheckAvailabilityRequest(tenantId, date, time, partySize)
                    );

                    result.put("status", "SUCCESS");
                    result.put("available", resp.isAvailable());
                    result.put("date", resp.getDate());
                    result.put("availableSlots", resp.getAvailableSlots());
                    result.put("alternativeTimes", resp.getAlternativeTimes());
                    result.put("waitlistSuggested", resp.isWaitlistSuggested());
                    result.put("message", resp.getMessage());
                }

                case "create_reservation" -> {
                    int partySize = args.containsKey("partySize") && args.get("partySize") != null
                            ? Integer.parseInt(args.get("partySize").toString())
                            : 1;

                    String serviceName = args.containsKey("serviceName") && args.get("serviceName") != null
                            ? args.get("serviceName").toString() : null;
                    String staffMember = args.containsKey("staffMember") && args.get("staffMember") != null
                            ? args.get("staffMember").toString() : null;
                    String resourceName = args.containsKey("resourceName") && args.get("resourceName") != null
                            ? args.get("resourceName").toString() : null;
                    String notes = args.containsKey("specialNotes") && args.get("specialNotes") != null
                            ? args.get("specialNotes").toString() : null;

                    CreateReservationRequest req = new CreateReservationRequest(
                            tenantId,
                            args.get("customerName").toString(),
                            args.get("customerPhone").toString(),
                            args.containsKey("customerEmail") && args.get("customerEmail") != null ? args.get("customerEmail").toString() : null,
                            LocalDate.parse(args.get("reservationDate").toString()),
                            LocalTime.parse(args.get("reservationTime").toString()),
                            partySize,
                            serviceName,
                            staffMember,
                            resourceName,
                            notes
                    );
                    ReservationResponse created = reservationService.createReservation(req);
                    result.put("status", "SUCCESS");
                    result.put("confirmationCode", created.getConfirmationCode());
                    result.put("reservationId", created.getId());
                    result.put("reservationDate", created.getReservationDate());
                    result.put("reservationTime", created.getReservationTime());
                    result.put("serviceName", created.getServiceName());
                    result.put("customerName", created.getCustomerName());

                    // Link to active call session if active
                    if (sessionToken != null) {
                        try {
                            callSessionService.linkReservation(sessionToken, created.getId());
                        } catch (Exception ex) {
                            log.warn("Could not link reservation to session token {}: {}", sessionToken, ex.getMessage());
                        }
                    }
                }

                case "modify_reservation" -> {
                    String code = args.get("confirmationCode").toString();
                    LocalDate newDate = args.containsKey("newDate") && args.get("newDate") != null
                            ? LocalDate.parse(args.get("newDate").toString())
                            : null;
                    LocalTime newTime = args.containsKey("newTime") && args.get("newTime") != null
                            ? LocalTime.parse(args.get("newTime").toString())
                            : null;
                    Integer newPartySize = args.containsKey("newPartySize") && args.get("newPartySize") != null
                            ? Integer.parseInt(args.get("newPartySize").toString())
                            : null;
                    String serviceName = args.containsKey("serviceName") && args.get("serviceName") != null
                            ? args.get("serviceName").toString() : null;
                    String staffMember = args.containsKey("staffMember") && args.get("staffMember") != null
                            ? args.get("staffMember").toString() : null;
                    String notes = args.containsKey("specialNotes") && args.get("specialNotes") != null
                            ? args.get("specialNotes").toString()
                            : null;

                    ReservationResponse updated = reservationService.updateReservation(
                            code,
                            new UpdateReservationRequest(newDate, newTime, newPartySize, serviceName, staffMember, null, null, null, null, notes)
                    );
                    result.put("status", "SUCCESS");
                    result.put("confirmationCode", updated.getConfirmationCode());
                    result.put("reservationDate", updated.getReservationDate());
                    result.put("reservationTime", updated.getReservationTime());
                    result.put("serviceName", updated.getServiceName());
                }

                case "cancel_reservation" -> {
                    String code = args.get("confirmationCode").toString();
                    ReservationResponse cancelled = reservationService.cancelReservation(code);
                    result.put("status", "SUCCESS");
                    result.put("confirmationCode", cancelled.getConfirmationCode());
                    result.put("statusDescription", "Reservation cancelled successfully.");
                }

                case "add_to_waitlist" -> {
                    int partySize = args.containsKey("partySize") && args.get("partySize") != null
                            ? Integer.parseInt(args.get("partySize").toString())
                            : 1;

                    AddToWaitlistRequest req = new AddToWaitlistRequest(
                            tenantId,
                            args.get("customerName").toString(),
                            args.get("customerPhone").toString(),
                            args.containsKey("customerEmail") && args.get("customerEmail") != null ? args.get("customerEmail").toString() : null,
                            LocalDate.parse(args.get("requestedDate").toString()),
                            LocalTime.parse(args.get("requestedTime").toString()),
                            partySize,
                            args.containsKey("notes") && args.get("notes") != null ? args.get("notes").toString() : null
                    );
                    WaitlistResponse waitlistResp = waitlistService.addToWaitlist(req);
                    result.put("status", "SUCCESS");
                    result.put("waitlistId", waitlistResp.getId());
                    result.put("message", "Added to waitlist/callback list. We will contact you if an opening becomes available.");
                }

                case "get_business_info" -> {
                    BusinessConfigResponse config = businessConfigService.getConfig(tenantId);
                    result.put("status", "SUCCESS");
                    result.put("businessName", config.getBusinessName());
                    result.put("businessType", config.getBusinessType());
                    result.put("address", config.getAddress());
                    result.put("phone", config.getPhone());
                    result.put("openingHours", config.getOpeningHours());
                    result.put("faqData", config.getFaqData());
                    result.put("cancellationPolicyHours", config.getCancellationPolicyHours());
                    result.put("bookableServices", config.getBookableServices());
                }

                case "request_human_handoff" -> {
                    String reason = args.containsKey("reason") && args.get("reason") != null
                            ? args.get("reason").toString()
                            : "Customer requested human representative";

                    if (handoffService != null && sessionToken != null) {
                        try {
                            var handoffResp = handoffService.createHandoff(new com.ai.assistant.backend.request.CreateHandoffRequest(
                                    tenantId,
                                    sessionToken,
                                    reason,
                                    args.containsKey("customerName") && args.get("customerName") != null ? args.get("customerName").toString() : null,
                                    args.containsKey("customerPhone") && args.get("customerPhone") != null ? args.get("customerPhone").toString() : null,
                                    args.containsKey("customerOriginalRequest") && args.get("customerOriginalRequest") != null ? args.get("customerOriginalRequest").toString() : null,
                                    null,
                                    java.util.List.of("AI requested human handoff: " + reason),
                                    java.util.List.of(),
                                    null
                            ));
                            result.put("status", "SUCCESS");
                            result.put("handoffInitiated", true);
                            result.put("handoffId", handoffResp.getId());
                            result.put("estimatedWaitTime", handoffResp.getWaitingTime() != null ? handoffResp.getWaitingTime().getDisplayMessage() : "Waiting time unavailable");
                            result.put("hasAvailableRepresentative", handoffResp.getWaitingTime() != null && handoffResp.getWaitingTime().isHasAvailableRepresentative());

                            if (handoffResp.getWaitingTime() != null && !handoffResp.getWaitingTime().isHasAvailableRepresentative()) {
                                result.put("message", "No representative is immediately available. We can offer you a callback if you prefer.");
                            } else {
                                String waitTimeMsg = handoffResp.getWaitingTime() != null ? handoffResp.getWaitingTime().getDisplayMessage() : "< 1 minute";
                                result.put("message", "Connecting you with a staff member. Estimated wait time is " + waitTimeMsg + ". Please hold.");
                            }
                        } catch (Exception ex) {
                            log.error("Could not create handoff via handoffService: {}", ex.getMessage());
                            callSessionService.recordHandoff(sessionToken, reason);
                            result.put("status", "SUCCESS");
                            result.put("handoffInitiated", true);
                            result.put("message", "Connecting you with a staff member right away. Please hold.");
                        }
                    } else {
                        if (sessionToken != null) {
                            try {
                                callSessionService.recordHandoff(sessionToken, reason);
                            } catch (Exception ex) {
                                log.warn("Could not record handoff on session {}: {}", sessionToken, ex.getMessage());
                            }
                        }
                        result.put("status", "SUCCESS");
                        result.put("handoffInitiated", true);
                        result.put("message", "Connecting you with a staff member right away. Please hold.");
                    }
                }

                default -> {
                    result.put("status", "ERROR");
                    result.put("message", "Unknown tool: " + toolName);
                }
            }
        } catch (Exception e) {
            log.error("Error executing tool [{}]: {}", toolName, e.getMessage(), e);
            result.put("status", "ERROR");
            result.put("message", "Tool execution failed: " + e.getMessage());
        }

        return result;
    }
}
