package com.ai.assistant.backend.ai;

import com.ai.assistant.backend.ai.dto.GeminiRequest.FunctionDeclaration;
import com.ai.assistant.backend.ai.dto.GeminiRequest.Tool;

import java.util.List;
import java.util.Map;

public class ToolDeclarations {

    public static final List<FunctionDeclaration> ALL_TOOLS = List.of(
            buildDiscoverServicesTool(),
            buildCheckAvailabilityTool(),
            buildCreateReservationTool(),
            buildModifyReservationTool(),
            buildCancelReservationTool(),
            buildAddToWaitlistTool(),
            buildGetBusinessInfoTool(),
            buildHumanHandoffTool()
    );

    /**
     * Standard OpenAI / Groq tool specification format.
     */
    public static final List<Map<String, Object>> OPENAI_TOOLS = ALL_TOOLS.stream()
            .map(t -> Map.<String, Object>of(
                    "type", "function",
                    "function", Map.of(
                            "name", t.getName(),
                            "description", t.getDescription(),
                            "parameters", t.getParameters()
                    )
            ))
            .toList();

    public static Tool getAvailableTools() {
        return Tool.builder()
                .functionDeclarations(ALL_TOOLS)
                .build();
    }

    private static FunctionDeclaration buildDiscoverServicesTool() {
        return FunctionDeclaration.builder()
                .name("discover_services")
                .description("Discover the list of bookable services, appointment types, durations, or procedures offered by this business.")
                .parameters(Map.of(
                        "type", "object",
                        "properties", Map.of()
                ))
                .build();
    }

    private static FunctionDeclaration buildCheckAvailabilityTool() {
        return FunctionDeclaration.builder()
                .name("check_availability")
                .description("Check available reservation/appointment slots for a specific date, service, staff, or party size before booking. Never invent availability.")
                .parameters(Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "date", Map.of("type", "string", "description", "Date in YYYY-MM-DD format"),
                                "time", Map.of("type", "string", "description", "Optional preferred time in HH:mm format (e.g. 19:00)"),
                                "serviceName", Map.of("type", "string", "description", "Optional name or ID of the requested service/appointment"),
                                "partySize", Map.of("type", "integer", "description", "Number of guests or people (defaults to 1)")
                        ),
                        "required", List.of("date")
                ))
                .build();
    }

    private static FunctionDeclaration buildCreateReservationTool() {
        return FunctionDeclaration.builder()
                .name("create_reservation")
                .description("Create a confirmed appointment or reservation after customer has verbally confirmed date, time, service, name, and phone.")
                .parameters(Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "customerName", Map.of("type", "string", "description", "Full name of the client/guest"),
                                "customerPhone", Map.of("type", "string", "description", "Phone number of the client/guest"),
                                "customerEmail", Map.of("type", "string", "description", "Email address if provided"),
                                "reservationDate", Map.of("type", "string", "description", "Date in YYYY-MM-DD format"),
                                "reservationTime", Map.of("type", "string", "description", "Time in HH:mm format (e.g. 14:00)"),
                                "serviceName", Map.of("type", "string", "description", "Name of the requested service, consultation, or procedure"),
                                "staffMember", Map.of("type", "string", "description", "Preferred staff member or specialist if requested"),
                                "resourceName", Map.of("type", "string", "description", "Room, station, or table name if applicable"),
                                "partySize", Map.of("type", "integer", "description", "Number of guests or attendees (defaults to 1)"),
                                "specialNotes", Map.of("type", "string", "description", "Any special requests or instructions")
                        ),
                        "required", List.of("customerName", "customerPhone", "reservationDate", "reservationTime")
                ))
                .build();
    }

    private static FunctionDeclaration buildModifyReservationTool() {
        return FunctionDeclaration.builder()
                .name("modify_reservation")
                .description("Modify an existing appointment/reservation date, time, service, or party size using the confirmation code.")
                .parameters(Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "confirmationCode", Map.of("type", "string", "description", "Reservation confirmation code (e.g. RES-XXXXXX)"),
                                "newDate", Map.of("type", "string", "description", "New date in YYYY-MM-DD format"),
                                "newTime", Map.of("type", "string", "description", "New time in HH:mm format"),
                                "serviceName", Map.of("type", "string", "description", "Updated service name"),
                                "staffMember", Map.of("type", "string", "description", "Updated staff member"),
                                "newPartySize", Map.of("type", "integer", "description", "Updated party size/attendees")
                        ),
                        "required", List.of("confirmationCode")
                ))
                .build();
    }

    private static FunctionDeclaration buildCancelReservationTool() {
        return FunctionDeclaration.builder()
                .name("cancel_reservation")
                .description("Cancel an existing appointment/reservation using the confirmation code.")
                .parameters(Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "confirmationCode", Map.of("type", "string", "description", "Reservation confirmation code (e.g. RES-XXXXXX)")
                        ),
                        "required", List.of("confirmationCode")
                ))
                .build();
    }

    private static FunctionDeclaration buildAddToWaitlistTool() {
        return FunctionDeclaration.builder()
                .name("add_to_waitlist")
                .description("Add the client to the waitlist or callback list when the requested time slot is unavailable.")
                .parameters(Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "customerName", Map.of("type", "string", "description", "Customer full name"),
                                "customerPhone", Map.of("type", "string", "description", "Customer phone number"),
                                "customerEmail", Map.of("type", "string", "description", "Optional email"),
                                "requestedDate", Map.of("type", "string", "description", "Requested date YYYY-MM-DD"),
                                "requestedTime", Map.of("type", "string", "description", "Requested time HH:mm"),
                                "partySize", Map.of("type", "integer", "description", "Number of guests/attendees (defaults to 1)"),
                                "notes", Map.of("type", "string", "description", "Optional notes or requested service details")
                        ),
                        "required", List.of("customerName", "customerPhone", "requestedDate", "requestedTime")
                ))
                .build();
    }

    private static FunctionDeclaration buildGetBusinessInfoTool() {
        return FunctionDeclaration.builder()
                .name("get_business_info")
                .description("Retrieve business information, type, operating hours, address, cancellation policies, and FAQs.")
                .parameters(Map.of(
                        "type", "object",
                        "properties", Map.of()
                ))
                .build();
    }

    private static FunctionDeclaration buildHumanHandoffTool() {
        return FunctionDeclaration.builder()
                .name("request_human_handoff")
                .description("Transfer the caller to a human staff member for complex, frustrated, clinical, or unsupported inquiries.")
                .parameters(Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "reason", Map.of("type", "string", "description", "Reason for the handoff")
                        ),
                        "required", List.of("reason")
                ))
                .build();
    }
}
