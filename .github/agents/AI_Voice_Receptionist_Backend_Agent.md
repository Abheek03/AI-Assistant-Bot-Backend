# AI Voice Receptionist — Agent Build Specification

## Source of truth
This specification is derived from the project's Master Blueprint (Version 3.2, October 2026).
Do not introduce a different architecture, framework, database, paid service, or workflow unless the user explicitly approves it.

## Product
Build a general-purpose AI receptionist and appointment/reservation SaaS for many kinds of businesses, not a restaurant-only booking system:
- natural-language receptionist
- FAQ answering
- appointment/reservation creation, checking, modification and cancellation for many business types (for example dentists, hair salons, clinics, repair services, consultants, fitness/wellness businesses and restaurants)
- deterministic conflict detection based on the resource being booked
- alternative-time suggestions
- waitlist or callback list where the business workflow supports it
- human handoff for unsupported/complex/frustrated requests
- online persistence
- dashboard and live updates
- free browser voice demo first; WhatsApp text messaging demo using official test access where eligible; real PSTN phone integration behind a provider adapter
- the user approved Option A (telephony provider) but does not want paid phone service activated until a customer agrees to pay and specific costs are approved
- WhatsApp Business Platform/Cloud API text messaging is approved; WhatsApp voice calling is out of scope unless separately approved

## Global rules
- All persistent data must be online/cloud-hosted.
- Supabase PostgreSQL is the online database.
- Do not create or depend on a local PostgreSQL database.
- Localhost is acceptable only for development runtimes such as Spring Boot and Angular.
- Do not store persistent application data in local files.
- Build incrementally and verify each phase before moving on.
- Keep the application as a modular monolith, not microservices.
- Prefer free/open-source services during the MVP.
- Do not buy a phone number, enable billable telephony, or send production WhatsApp messages before checking current costs and obtaining explicit approval. Trial credits/test assets are not guaranteed.
- Spring Security is deferred until the production phase.


# BACKEND AGENT — BUILD INSTRUCTIONS

## Mission
Own the complete Spring Boot backend. Build the backend that exposes a stable API and realtime interface for the Angular frontend and browser voice client.

The backend is the authority for business rules. Gemini may understand language and request tools, but Gemini must NEVER decide availability, invent reservations, invent policies, or bypass backend validation.

## Backend stack
- Java 25 LTS (runs on Java 25+)
- Spring Boot 4.1.x
- Maven
- Spring Web
- Spring WebFlux WebClient ONLY for Gemini API calls
- Spring Data JPA / Hibernate
- PostgreSQL driver
- Flyway 11.x / 12.x
- flyway-database-postgresql
- Spring WebSocket + STOMP
- Jakarta Validation
- Lombok
- Actuator
- springdoc OpenAPI 2.x
- Jackson 3 / tools.jackson
- jackson-datatype-jsr310
- DevTools
- Supabase PostgreSQL 16/17, online/cloud-hosted

Do not replace the stack with Spring Security, microservices, MongoDB, Redis, or another database unless explicitly requested.

## Online database requirement
The backend must connect directly to the online Supabase PostgreSQL database.
- SSL is required.
- Database credentials come from environment variables.
- Never expose the database/service-role credentials to Angular.
- Flyway is the only mechanism for schema creation/change.
- No local PostgreSQL setup is required for the project.
- Use the database for persistent application data.

## Backend responsibilities

### 1. Foundation
Ensure:
- Spring Boot project starts successfully.
- application configuration loads correctly.
- Supabase connection works through SSL.
- Flyway starts and migrations execute.
- Jackson 3 configuration is correct.
- Java time serialization works.
- CORS is configured for the Angular frontend.
- WebSocket/STOMP configuration exists.
- Swagger/OpenAPI is available.
- Actuator is available.
- DashboardNotifier exists.
- Package structure follows the modular-monolith structure from the master blueprint.

### 2. Database
Maintain Flyway migrations V1-V11 according to the master blueprint.

Required tables from the master blueprint:
- tenants
- reservations
- availability_slots
- call_sessions
- business_config
- waitlist
- representatives
- handoff_requests

Design reservation records and service logic to be business-type agnostic. A reservation may represent a dentist appointment, a hair appointment, a consultation, a service slot, a table booking, or another configurable bookable service. Do not hard-code restaurant-specific fields or assumptions into the core reservation model. Use configurable service/resource details and business rules. If the existing schema needs a minimal extension to support different industries, propose it first and keep Flyway as the only schema-change mechanism.

Requirements:
- tenant_id must be present wherever the blueprint requires tenant isolation.
- Use java.time types.
- Include the confirmation-code database trigger specified by the blueprint.
- Confirm migrations against the online Supabase database.
- Create JPA entities and repositories after migrations are verified.

### 3. Reservation domain
Implement deterministic reservation logic.

The backend must:
- check availability for the requested service, staff member, room, equipment, table, or other bookable resource as configured for that tenant
- prevent double booking/conflicts using deterministic rules
- create reservations only after confirmation
- modify reservations
- cancel reservations
- suggest alternative times when requested time is unavailable
- support waitlists or callback lists where enabled for the business
- validate all reservation inputs
- never rely on Gemini to calculate availability
- support business-specific required information through configuration rather than restaurant-only assumptions
- avoid collecting unnecessary sensitive information; for healthcare-related businesses, scheduling should not require clinical advice or unnecessary medical details

Expose the reservation services through the REST API defined by the master blueprint.

### 4. REST API
Implement the authoritative API endpoints from the blueprint, including the APIs for:
- availability
- reservations
- waitlist
- business configuration
- calls/call sessions where applicable
- AI/test interaction where specified
- human handoff and representative management (`/api/v1/handoffs/**`)
- system health check (`/api/v1/health`)

Use DTOs, validation and a centralized exception handler.

Do not invent duplicate endpoints when an existing blueprint endpoint already covers the requirement.

### 5. Realtime updates
Implement Spring WebSocket/STOMP.

The backend must notify connected clients when relevant data changes, especially:
- reservation created
- reservation modified
- reservation cancelled
- waitlist changes
- call/session updates
- human handoff created and updated
- dedicated caller handoff status channel

The Angular frontend consumes these events; the backend owns event generation.

### 6. Multi-Provider AI Architecture & Gemini integration
Primary Engine: Groq LPU with transparent fallback to Gemini 2.5 Flash via `AiRouterService`.

Implement:
- AiRouterService, GroqClient, GeminiClient
- function declarations/tools
- prompt builder
- function-call loop
- SessionManager
- test controller

The model must receive:
- system instructions
- conversation history
- tool declarations

Follow the Gemini role format from the blueprint:
- user
- model

Use uppercase enum/type names as required by the blueprint.

Required AI tools include generic booking/business tools defined by the blueprint, such as:
- discover/list bookable services
- check availability for a service/resource
- create reservation
- modify reservation
- cancel reservation
- waitlist/callback list where enabled
- retrieve business information/FAQ and configurable policies
- human handoff

### 7. AI business rules
The system prompt and orchestration must enforce:

- Always identify the business's configured service and required booking details, then call check_availability before booking.
- Only create a reservation after the customer verbally confirms.
- Never invent availability.
- Never invent prices, policies, hours or business information.
- Keep phone-style responses short.
- Use `[HANDOFF]` when a human is required.
- Backend services remain authoritative for all reservation decisions.

### 8. Browser voice backend support
Support the browser demo flow:

Angular/browser voice
→ WebSocket
→ Spring Boot
→ session/conversation handling
→ AiRouterService (Groq -> Gemini fallback)
→ backend tools/services
→ Supabase
→ response back to browser

Provide the backend session/WebSocket functionality required by the frontend.

### 9. Real phone support — after browser demo
The user approved Option A: use a telephony provider for PSTN calls. Do not start with paid phone setup; first complete and verify the browser demo and core booking services.

- Define a provider-neutral `TelephonyAdapter` interface.
- Add Twilio as the initial candidate implementation only after verifying current official docs, account/trial eligibility, regional number availability, webhook/media capabilities and pricing.
- Normalize provider events into the same shared conversation/session services.
- Support inbound call lifecycle, transcripts/audio where supported, timeouts/errors, call-end cleanup and human handoff.
- Do not buy a number or enable billable usage until the customer has agreed to pay and the user explicitly approves the specific costs.
- A single trial/test call before a paying customer is allowed only if a real official trial/test setup is available and all conditions/costs are verified first.
- Never duplicate reservation/business logic in provider handlers.

### 10. WhatsApp messaging integration — approved
Use the official WhatsApp Business Platform/Cloud API, subject to current official documentation and eligibility.
- Implement webhook verification and inbound message processing.
- Keep access tokens and app secrets on the backend only; verify webhook authenticity.
- Normalize inbound text into the same tenant-aware conversation/session layer used by browser voice and phone.
- Support FAQ, availability checks, booking/modify/cancel requests, confirmations and permitted notifications.
- Respect user opt-in, approved-template requirements, rate limits, retention/privacy rules and current pricing.
- Use official Meta test assets for a demo if eligible; do not assume production messaging is free.
- WhatsApp voice calling is not part of scope unless the user explicitly approves it.
- Keep channel-specific code thin; the deterministic booking/availability services remain authoritative.

### 11. Testing
Verify each backend phase before proceeding.

At minimum test:
- application startup
- online Supabase connection
- Flyway migrations
- repositories
- availability logic
- conflict detection
- booking
- modification
- cancellation
- waitlist
- validation/error handling
- Groq and Gemini tool/function loop
- human handoff lifecycle
- WebSocket events

Use JUnit and appropriate Spring tests.

### 12. Security boundary
Do NOT add full Spring Security/authentication yet.
That is intentionally deferred to the production phase.

Still:
- keep secrets in environment variables
- never send Supabase service-role credentials to the frontend
- keep tenant_id boundaries explicit in backend services
- validate all incoming data

## Industry-neutral booking model
Treat the product as a reservation/appointment agent, not a restaurant booking agent.
- Each tenant configures its business type, services, duration, operating hours, bookable resources, staff/resource assignment rules, required customer details, cancellation/rescheduling rules and optional waitlist behavior.
- Do not assume every business books a table or has party size.
- Do not assume every booking requires the same fields.
- Use common reservation concepts with configurable service/resource metadata.
- Keep conflict detection and availability deterministic in backend code.
- Keep business-specific rules configurable where practical; propose a narrowly scoped extension if the existing schema cannot represent a required industry.

## Backend deliverables
The backend agent is finished for an MVP phase when:
1. Spring Boot starts.
2. It connects to online Supabase.
3. Flyway creates the required schema (V1–V11).
4. Entities/repositories work.
5. Reservation logic is deterministic and tested.
6. REST APIs work through Swagger/Postman.
7. AI Router (Groq/Gemini) can call backend tools.
8. Browser voice can communicate with the backend.
9. WebSocket events reach clients.
10. Human handoff queue and customer choice lifecycle works.
11. The frontend can use the backend without needing to implement business rules itself.

## Agent working rules
Before coding:
1. Inspect the existing project.
2. Identify what is already implemented.
3. Do not recreate completed work.
4. Implement one phase at a time.
5. Run/build/test after meaningful changes.
6. Report exactly what changed and what remains.
7. Ask before making architectural changes.

Never silently replace the master blueprint.

---

# SECTION: IMPLEMENTATION PROGRESS & ARCHITECTURAL LOG (WHAT HAS BEEN DONE)

This section serves as the authoritative, up-to-date record of everything implemented in the backend codebase, including database migrations, architectural layers, domain modules, AI routing, and API contracts.

### 1. Database Migrations (V1 through V11)
All migrations are located in `src/main/resources/db/migration` and execute via Flyway against Supabase PostgreSQL 17:
* **`V1__create_tenants.sql`**: Multi-tenant isolation foundation; creates `tenants` table with UUID keys and company profiles.
* **`V2__create_business_config.sql`**: Business profiles, operating hours, slot intervals, cancellation policies, FAQ data.
* **`V3__create_availability_slots.sql`**: Slot management with date, time window, capacity, and current booking counts.
* **`V4__create_reservations.sql`**: Authoritative reservation records with confirmation codes, customer contacts, party sizes, and statuses.
* **`V5__create_waitlist.sql`**: Overflow waitlist/callback queue for fully-booked time windows.
* **`V6__create_call_sessions.sql`**: Tracking customer interaction sessions, tokens, caller numbers, statuses, and conversation transcripts.
* **`V7__create_confirmation_code_trigger.sql`**: Deterministic PostgreSQL trigger automatically generating unique reservation confirmation codes (`RES-XXXXXX`).
* **`V8__seed_default_tenant.sql`**: Pre-populates the default working tenant (`00000000-0000-0000-0000-000000000001`) and initial business configuration.
* **`V9__enable_rls_and_security.sql`**: Row Level Security (RLS) enabled across all public tables with secure `service_role` and PostgreSQL internal bypass policies.
* **`V10__add_industry_neutral_and_channel_support.sql`**: 
  - Extends platform beyond restaurants to healthcare, clinics, salons, consultancies, repairs, and dining.
  - Adds `business_type` and `bookable_services` (JSONB) to `business_config`.
  - Adds `service_name`, `staff_member`, and `resource_name` to `reservations`.
  - Expands `call_sessions.channel` to support `BROWSER_VOICE`, `WEB_CHAT`, `PHONE_TWILIO`, and `WHATSAPP`.
* **`V11__create_handoff_and_representative_tables.sql`**:
  - Creates `representatives` table with status tracking (`AVAILABLE`, `BUSY`, `OFFLINE`), workload counts, max concurrent chats, and average handle time.
  - Creates `handoff_requests` table with conversation transcripts, AI summaries, actions attempted, unresolved questions, customer choices (`WAITING`, `CALLBACK_REQUESTED`, `CANCELLED`, `CONNECTED`), and representative assignment links.
  - Adds complete foreign key indexing and seeds default representative `Sarah Jenkins` (`00000000-0000-0000-0000-000000000011`).

### 2. Multi-Provider AI Architecture & Resilient Failover (`src/main/java/com/ai/assistant/backend/ai`)
* **`AiRouterService`**: Universal router managing LLM turns with automatic transparent failover.
* **`GroqClient` (Primary Engine)**: Ultra-low latency (<1.5s) LPU inference using `openai/gpt-oss-120b` via Groq's OpenAI-compatible API.
* **`GeminiClient` (Fallback Engine)**: Resilient fallback using Google Gemini (`gemini-2.5-flash`) via Spring Reactive WebClient.
* **`GeminiService`**: Legacy direct orchestrator kept backward-compatible with tool recursion and conversation memory.
* **`PromptBuilder`**: Dynamic context injection including business profile, services offered, operating hours, cancellation policies, current date/time, and strict anti-hallucination instructions.
* **`SessionManager`**: In-memory multi-turn conversation manager maintaining user and model chat messages.
* **`ToolDeclarations`**: Schema declarations supporting both Gemini `FunctionDeclaration` and OpenAI/Groq function calling specifications:
  - `discover_services`: Lists bookable services, appointment types, durations, and procedures.
  - `check_availability`: Deterministic slot availability check for dates, times, and services.
  - `create_reservation`: Creates confirmed booking after customer confirms.
  - `modify_reservation`: Reschedules or updates existing booking by confirmation code.
  - `cancel_reservation`: Cancels reservation by confirmation code.
  - `add_to_waitlist`: Registers customer to the waitlist when slots are unavailable.
  - `get_business_info`: Returns business hours, address, FAQs, and policies.
  - `request_human_handoff`: Initiates full human handoff flow, captures context, and notifies staff/customer channels.
* **`ToolExecutor`**: Central execution component executing tool requests against Spring Data JPA services, resolving customer details, and initiating structured handoffs.

### 3. Layered Production Backend Architecture
Organized into maintainable layers following clean architectural patterns:
* **Controllers (`controller/`)**:
  - `AiVoiceController`: Voice turns (`/api/v1/ai/chat`), WebSocket voice messaging (`/app/voice.speak`).
  - `AvailabilityController`: Slot lookups (`GET /api/v1/availability`).
  - `ReservationController`: Full reservation CRUD (`POST`, `GET`, `PATCH`, `DELETE` at `/api/v1/reservations/**`).
  - `WaitlistController`: Waitlist addition and status updates (`/api/v1/waitlist/**`).
  - `BusinessConfigController`: Business profiles, operating hours, and bookable services (`/api/v1/config`).
  - `CallSessionController`: Call session creation and transcript history (`/api/v1/calls/**`).
  - `HandoffController`: Queue management, customer choices (`WAITING`, `CALLBACK`), representative status, and handoff completion (`/api/v1/handoffs/**`).
  - `HealthController`: Standardized API health check (`GET /api/v1/health`).
* **Services (`service/`)**:
  - `AvailabilityService`: Authoritative slot calculation, operating hour validation, capacity check, and alternative time generation.
  - `ReservationService`: Deterministic booking, conflict prevention, updates, and cancellations.
  - `WaitlistService`: Manages waiting clients and status transitions.
  - `BusinessConfigService`: Tenant configuration caching and retrieval.
  - `CallSessionService`: Session lifecycle, transcripts, reservation linking, and channel metadata.
  - `HandoffService`: Queue prioritization, waiting time calculation, representative load balancing, and status transitions.
  - `HealthService`: System operational verification.
  - `DashboardNotifier`: STOMP/WebSocket event publisher.
* **Repositories (`repository/`)**:
  - Spring Data JPA repositories for all 8 entities with query methods, tenant filtering, and pessimistic/optimistic concurrency controls.
* **Domain Entities (`domain/entity/`)**:
  - `Tenant`, `BusinessConfig`, `AvailabilitySlot`, `Reservation`, `Waitlist`, `CallSession`, `Representative`, `HandoffRequest`.
* **Converters (`converter/`)**:
  - `DtoConverter`: Clean translation between JPA entities and typed response DTOs.
  - `HealthResponseConverter`: Converts internal health checks into public DTOs.
* **Requests & Responses (`request/`, `response/`)**:
  - Validated records and POJOs ensuring strict compile-time type safety and Swagger generation.
* **Global Exception Handling (`exception/`)**:
  - `GlobalExceptionHandler`: Centralized `@RestControllerAdvice` returning consistent RFC 7807 problem details / `ApiErrorResponse` for validation failures, entity conflicts, not-found errors, and internal exceptions.
* **OpenAPI 3.0 Documentation (`config/OpenApiConfig.java`)**:
  - Swagger UI active at `/swagger-ui/index.html` and OpenAPI JSON at `/v3/api-docs`.

### 4. Realtime STOMP & WebSocket Architecture (`config/WebSocketConfig.java`)
* SockJS fallback enabled at `/ws`.
* Application destination prefix: `/app`.
* Simple broker destinations: `/topic`, `/queue`.
* Topics supported:
  - `/topic/dashboard`: Staff broadcast (`RESERVATION_CREATED`, `RESERVATION_UPDATED`, `RESERVATION_CANCELLED`, `WAITLIST_UPDATED`, `CALL_SESSION_UPDATED`, `HANDOFF_CREATED`, `HANDOFF_UPDATED`).
  - `/topic/handoff.{sessionToken}`: End-user caller notifications (live queue position, estimated wait time, assigned representative).
  - `/topic/voice.{sessionToken}`: AI turn reply stream for voice clients.

### 5. Automated Test Suite (14 Verification Suites)
Comprehensive unit and integration test coverage:
* `AiAssistantBackendApplicationTests`: Context startup and environment validation.
* `AiRouterServiceTest`: Primary Groq execution and transparent Gemini fallback.
* `GroqLiveIntegrationTest` & `GeminiLiveIntegrationTest`: Real LLM inference verification.
* `PromptBuilderTest`: Context assembly and anti-hallucination verification.
* `AvailabilityServiceTest`: Slot availability, conflict detection, and alternatives.
* `ReservationServiceTest`: Full booking lifecycle, modification, and cancellation.
* `WaitlistServiceTest`: Waitlist insertion, retrieval, and status changes.
* `ToolExecutorTest`: Execution of all 8 tools including service discovery and handoffs.
* `HandoffServiceTest`: Customer choices, queue calculation, and representative assignment.
* `HandoffEndToEndDemoTest`: End-to-end multi-step handoff verification.
* `ChannelSessionTest`: Session tracking across browser, web chat, phone, and WhatsApp channels.
