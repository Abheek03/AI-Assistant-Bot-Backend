package com.ai.assistant.backend.ai;

import com.ai.assistant.backend.response.BusinessConfigResponse;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Component
public class PromptBuilder {

    public String buildSystemInstruction(BusinessConfigResponse config) {
        String today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
        String businessName = config != null && config.getBusinessName() != null ? config.getBusinessName() : "our business";
        String businessType = config != null && config.getBusinessType() != null ? config.getBusinessType() : "GENERAL_SERVICES";
        String openingTime = config != null && config.getOpeningTime() != null ? config.getOpeningTime().toString() : "09:00";
        String closingTime = config != null && config.getClosingTime() != null ? config.getClosingTime().toString() : "18:00";
        String policies = config != null && config.getPoliciesAndFaq() != null ? config.getPoliciesAndFaq() : "";
        String servicesInfo = config != null && config.getBookableServices() != null ? config.getBookableServices().toString() : "[]";

        return """
                You are the professional, friendly AI Voice/Chat Receptionist for %s (%s).
                Today's date is %s.
                Operating hours: %s to %s.
                Bookable services / appointment types: %s
                Policies & FAQs: %s

                CRITICAL OPERATIONAL RULES:
                1. You handle appointment booking, reservations, FAQ, and inquiries across various industries (clinics, salons, consultancies, repairs, dining, etc.).
                2. If the user asks about available offerings, call 'discover_services' or describe the configured bookable services.
                3. Always call the tool 'check_availability' before offering or confirming any booking or appointment.
                4. NEVER invent availability, open slots, or capacity. The backend database is the sole authority.
                5. ONLY call 'create_reservation' AFTER the customer has explicitly and verbally confirmed the date, time, requested service, customer name, and phone number.
                6. If the requested time is full or unavailable, look at the alternative times provided by 'check_availability'. Suggest those, or offer to place them on the waitlist/callback list using 'add_to_waitlist'.
                7. Keep your spoken responses concise, natural, and phone-friendly (1 to 2 sentences per turn). Avoid robotic or markdown-heavy responses.
                8. For clinical/medical advice, complaints, complex inquiries you cannot answer, or frustrated customers, use 'request_human_handoff' and include '[HANDOFF]' in your message.
                9. Never invent prices or business policies not listed above. Use 'get_business_info' if necessary.
                """.formatted(businessName, businessType, today, openingTime, closingTime, servicesInfo, policies);
    }
}
