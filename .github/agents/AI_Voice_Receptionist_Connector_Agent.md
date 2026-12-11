# AI Voice Receptionist — Connector Agent Specification

---

# SECTION A: BACKEND SYSTEM CHANGES (Master Blueprint v3.2 / October 2026)

Before configuring or modifying the frontend client, review this summary of changes implemented on the backend:

1. **Universal Multi-Provider AI Architecture with Transparent Failover**:
   - Backend uses a generic **`AiRouterService`** supporting multiple LLM engines.
   - **Primary Engine**: **Groq (LPU Inference)** using `openai/gpt-oss-120b` for ultra-low latency (<1.5s) voice/chat turns.
   - **Fallback Engine**: **Google Gemini AI** (`gemini-2.5-flash`) with automatic backoff and retry.
   - **Failover Logic**: If the primary engine encounters rate limits (429), capacity errors (503), or network issues, the backend router **automatically falls back to Gemini on the same turn** without failing the user request.
   - Credentials remain in the backend `.env` (`GROQ_API_KEY`, `GEMINI_API_KEY`); the frontend interacts with a single unified `/api/v1/ai/chat` endpoint and STOMP topic `/app/voice.speak`.

2. **Industry-Neutral Booking & Appointment Model (Migration V10)**:
   - The platform is **no longer restaurant-specific**; it supports clinics, dentists, salons, consultancies, repair services, fitness/wellness, and dining.
   - **`business_config` extended**:
     - `business_type`: e.g. `'HEALTHCARE'`, `'SALON'`, `'CONSULTING'`, `'REPAIR'`, `'RESTAURANT'`, `'GENERAL_SERVICES'`.
     - `bookable_services`: JSON array describing bookable services/procedures (`id`, `name`, `durationMinutes`, `capacityPerSlot`).
   - **`reservations` extended**:
     - `service_name`: Requested service, procedure, or consultation name.
     - `staff_member`: Optional requested specialist, stylist, or doctor.
     - `resource_name`: Optional station, room, chair, or table.
     - `party_size`: Defaults to `1` (optional for appointments where party size is irrelevant).

3. **Complete Human Handoff & Representative Management Lifecycle (Migration V11)**:
   - **Full Context & Transcript Preservation**: Handoff requests retain full conversation transcripts, AI summaries, actions attempted, unresolved questions, and customer details.
   - **Representative Management**: Representatives table tracks status (`AVAILABLE`, `BUSY`, `OFFLINE`), active workload count, max concurrent chats, and average handle time.
   - **Queue & Waiting Time Estimation**: Dynamic calculation of estimated wait time, queue position, and staff availability.
   - **Customer Choice Support**: Customers can choose to **Wait in queue** (`WAITING`), **Request a callback** (`CALLBACK_REQUESTED`), or **Cancel handoff** (`CANCELLED`).
   - **Automatic Session Disconnect upon Callback/Cancel**: When a customer submits a callback request (with their contact number) or cancels the handoff, the backend **automatically marks the CallSession as `COMPLETED`, broadcasts the session update on `/topic/dashboard`, and clears active conversation history**. The frontend voice/chat client should immediately stop speech recognition/audio playback and show the confirmation screen.
   - **Representative Workflow**: Staff can view the queue, accept incoming handoffs (`POST /api/v1/handoffs/{id}/accept`), and mark handoffs resolved with internal notes (`POST /api/v1/handoffs/{id}/complete`).
   - **Dual Realtime Handoff Notifications**:
     - Staff dashboard receives `HANDOFF_CREATED` and `HANDOFF_UPDATED` on `/topic/dashboard`.
     - End-user caller receives dedicated handoff updates on `/topic/handoff.{sessionToken}` (e.g. queue movement, rep connection, waiting time updates).

4. **On-Demand Slot Provisioning for Any Reservation Time**:
   - The backend `reserveCapacity` method now **automatically creates slots on-demand** if the user or frontend selects a time that wasn't part of the regular operating-hours slot generation (e.g. ad-hoc appointment times like `14:15` or off-interval times).
   - This eliminates `404 Not Found` ("Slot not found for [date] at [time]") errors when creating bookings directly from forms.

5. **Expanded AI Tool Declarations**:
   - New tool: **`discover_services`** enables the AI to inspect and describe bookable offerings for the active tenant.
   - Updated tools: `check_availability`, `create_reservation`, and `modify_reservation` accept `serviceName`, `staffMember`, and `resourceName`.
   - Updated tool: **`request_human_handoff`** directly creates a structured handoff request linked to the active call session, records the initial summary/context, calculates waiting time, and notifies staff and customer channels.

6. **Multi-Channel Call Sessions**:
   - `CallSession.ChannelType` includes:
     - `BROWSER_VOICE`: WebRTC / browser speech recognition demo.
     - `WEB_CHAT`: Embedded customer chat widget.
     - `PHONE_TWILIO`: Inbound PSTN phone call.
     - `WHATSAPP`: Inbound WhatsApp Business Platform text conversation.

7. **Layered Architecture, Validation & OpenAPI 3.0**:
   - Production layered architecture: controllers, services, repositories, domain entities, DTO converters, requests, and responses.
   - Input validation with `@Valid` on all POST/PATCH/PUT endpoints.
   - OpenAPI / Swagger 3.0 documentation available at `/swagger-ui/index.html` and `/v3/api-docs`.
   - Dedicated health endpoint at `GET /api/v1/health` returning `UP` and ISO timestamps.

---

# SECTION B: FRONTEND CLIENT INTEGRATION SPECIFICATION

## Mission

Build the Angular client integration for the AI Voice Receptionist. The frontend provides a browser demo and staff-facing views; the Spring Boot backend remains authoritative for reservation rules, availability, tenant selection, AI tool execution, handoff orchestration, and persistence.

### Product features the frontend supports

- Browser-based natural-language receptionist and FAQ interaction.
- Reservation availability lookup, creation, modification, and cancellation.
- Alternative-time display and waitlist signup/status management.
- Complete AI-to-human handoff flow:
  - Realtime queue position and estimated wait time display.
  - Customer choice options: "Wait in Queue", "Request a Callback", or "Cancel Request".
  - Staff handoff queue dashboard with transcript, AI summary, actions attempted, and accept/resolve actions.
  - Staff representative availability switcher (AVAILABLE, BUSY, OFFLINE).
- Staff dashboard with reservation, waitlist, call-session, and handoff live events via WebSocket/STOMP.
- Browser voice demo using browser speech recognition and speech synthesis where supported.

---

## 1. Runtime and environment configuration

The frontend uses an `environment.ts` file to configure the API base URL and tenant ID:

```typescript
export const environment = {
  production: false,
  apiBaseUrl: '/api/v1',
  tenantId: '00000000-0000-0000-0000-000000000001',
  backendContract: {
    realtime: {
      url: '/ws',
      dashboardTopic: '/topic/dashboard',
      handoffTopicPrefix: '/topic/handoff.',
      voiceTopicPrefix: '/topic/voice.',
      voiceDestination: '/app/voice.speak',
    },
  },
};
```

---

## 2. Frontend Routing (`src/app/app.routes.ts`)

The frontend is structured with the following routes:
- `/sign-in` (Guest)
- `/client/reservations` (Client)
- `/` or `/overview` (Admin Dashboard)
- `/voice` (Voice Demo)
- `/reservations` (Admin Reservations)
- `/availability` (Admin Availability)
- `/waitlist` (Admin Waitlist)
- `/sessions` (Admin Call Sessions)
- `/handoffs` (Admin Handoffs Queue)
- `/settings` (Admin Settings)
- `/system-check` (Admin System Check)

---

## 3. TypeScript API Models (`src/app/core/models/ai-receptionist.models.ts`)

The frontend models:

```typescript
export type DashboardEventType =
  | 'RESERVATION_CREATED'
  | 'RESERVATION_UPDATED'
  | 'RESERVATION_CANCELLED'
  | 'WAITLIST_UPDATED'
  | 'CALL_SESSION_UPDATED'
  | 'HANDOFF_CREATED'
  | 'HANDOFF_UPDATED';

export interface RealtimeDashboardEvent<T = unknown> {
  type: DashboardEventType;
  timestamp: string;
  data: T;
}

export interface CustomerHandoffRealtimeEvent {
  type: 'HANDOFF_STATUS_CHANGE';
  timestamp: string;
  data: HandoffResponse;
}

export interface HealthResponse {
  status: string;
  checkedAt: string;
}

export interface AiChatRequest {
  tenantId: string;
  sessionToken: string;
  message: string;
}

export interface AiChatResponse {
  sessionToken: string;
  reply: string;
  handoffRequired: boolean;
}

export interface SlotInfo {
  startTime: string;
  endTime: string;
  remainingCapacity: number;
}

export interface AvailabilityResponse {
  available: boolean;
  date: string;
  requestedTime?: string | null;
  partySize: number;
  availableSlots: SlotInfo[];
  alternativeTimes: string[];
  waitlistSuggested: boolean;
  message?: string;
}

export interface CheckAvailabilityRequest {
  tenantId?: string;
  date: string;
  preferredTime?: string;
  partySize: number;
}

export interface CreateReservationRequest {
  tenantId?: string;
  customerName: string;
  customerPhone: string;
  customerEmail?: string;
  reservationDate: string;
  reservationTime: string;
  partySize: number;
  serviceName?: string;
  staffMember?: string;
  resourceName?: string;
  specialNotes?: string;
}

export interface UpdateReservationRequest {
  reservationDate?: string;
  reservationTime?: string;
  partySize?: number;
  serviceName?: string;
  staffMember?: string;
  resourceName?: string;
  customerName?: string;
  customerPhone?: string;
  customerEmail?: string;
  specialNotes?: string;
}

export type ReservationStatus = 'PENDING' | 'CONFIRMED' | 'CANCELLED' | 'COMPLETED' | 'NO_SHOW';

export interface ReservationResponse {
  id: string;
  tenantId: string;
  confirmationCode: string;
  customerName: string;
  customerPhone: string;
  customerEmail?: string | null;
  reservationDate: string;
  reservationTime: string;
  partySize: number;
  serviceName?: string | null;
  staffMember?: string | null;
  resourceName?: string | null;
  status: ReservationStatus;
  specialNotes?: string | null;
  createdAt: string;
}

export type WaitlistStatus = 'WAITING' | 'NOTIFIED' | 'CONVERTED' | 'EXPIRED' | 'CANCELLED';

export interface AddToWaitlistRequest {
  tenantId?: string;
  customerName: string;
  customerPhone: string;
  customerEmail?: string;
  requestedDate: string;
  requestedTime: string;
  partySize: number;
  notes?: string;
}

export interface WaitlistResponse {
  id: string;
  tenantId: string;
  customerName: string;
  customerPhone: string;
  customerEmail?: string | null;
  requestedDate: string;
  requestedTime: string;
  partySize: number;
  status: WaitlistStatus;
  notes?: string | null;
  createdAt: string;
}

export interface BookableService {
  id: string;
  name: string;
  durationMinutes: number;
  capacityPerSlot?: number;
}

export interface BusinessConfigResponse {
  id: string;
  tenantId: string;
  businessName: string;
  businessType?: string;
  bookableServices?: BookableService[];
  phoneNumber?: string | null;
  timezone: string;
  openingTime: string;
  closingTime: string;
  slotIntervalMinutes: number;
  maxPartySize: number;
  maxDaysInAdvance: number;
  policiesAndFaq?: string | null;
}

export type CallChannel = 'BROWSER_VOICE' | 'PHONE_TWILIO' | 'WEB_CHAT' | 'WHATSAPP';
export type CallStatus = 'ACTIVE' | 'COMPLETED' | 'TRANSFERRED_HANDOFF' | 'FAILED';

export interface CallTranscriptEntry {
  role: string;
  text: string;
  time: number;
}

export interface CallSessionResponse {
  id: string;
  tenantId: string;
  sessionToken: string;
  callerPhone?: string | null;
  channel: CallChannel;
  status: CallStatus;
  transcript: CallTranscriptEntry[];
  intent?: string | null;
  handoffReason?: string | null;
  createdAt: string;
}

export type HandoffStatus = 'PENDING' | 'ASSIGNED' | 'IN_PROGRESS' | 'RESOLVED' | 'CANCELLED';
export type CustomerChoice = 'WAITING' | 'CALLBACK_REQUESTED' | 'CANCELLED' | 'CONNECTED';
export type RepresentativeStatus = 'AVAILABLE' | 'BUSY' | 'OFFLINE';

export interface WaitingTimeResponse {
  estimatedWaitSeconds: number | null;
  displayMessage: string;
  queuePosition: number;
  availableRepresentatives: number;
  hasAvailableRepresentative: boolean;
}

export interface HandoffTranscriptEntry {
  role?: string;
  text?: string;
  time?: number;
  timestamp?: string;
}

export interface HandoffResponse {
  id: string;
  tenantId: string;
  sessionId?: string | null;
  sessionToken: string;
  customerName?: string | null;
  customerPhone?: string | null;
  customerChoice: CustomerChoice;
  status: HandoffStatus;
  priority: number;
  reason: string;
  customerOriginalRequest?: string | null;
  reservationDetails?: Record<string, unknown> | null;
  actionsAttempted?: string[] | null;
  unresolvedQuestions?: string[] | null;
  aiSummary?: string | null;
  transcript?: HandoffTranscriptEntry[] | null;
  assignedRepresentativeId?: string | null;
  assignedRepresentativeName?: string | null;
  assignedAt?: string | null;
  resolvedAt?: string | null;
  internalNotes?: string | null;
  createdAt: string;
  updatedAt: string;
  waitingTime?: WaitingTimeResponse | null;
}

export interface CustomerHandoffChoiceRequest {
  choice: 'WAITING' | 'CALLBACK_REQUESTED' | 'CANCELLED';
  callbackPhone?: string;
  customerName?: string;
}

export interface CompleteHandoffRequest {
  internalNotes?: string;
}

export interface RepresentativeResponse {
  id: string;
  tenantId: string;
  name: string;
  email: string;
  status: RepresentativeStatus;
  activeHandoffCount: number;
  maxConcurrentChats: number;
  averageHandleTimeSeconds: number;
  createdAt: string;
  updatedAt: string;
}

export interface CreateCallSessionRequest {
  channel: CallChannel;
  callerPhone?: string;
}

export interface ApiErrorResponse {
  status: number;
  error: string;
  message: string;
  details?: Record<string, string> | null;
  timestamp: string;
}
```

---

## 4. Angular HTTP Service Pattern (`src/app/core/backend/`)

The frontend uses a modular service pattern. A generic `BackendApiService` handles the base HTTP requests, and specific domain services inject it.

### BackendApiService
```typescript
@Injectable({ providedIn: 'root' })
export class BackendApiService {
  request<TResponse>(method: string, path: string, body?: unknown, params?: HttpParams): Observable<TResponse>;
}
```

### Domain Services
- **ReservationsService**: `list()`, `details()`, `create()`, `update()`, `cancel()`
- **AvailabilityService**: `query()`, `check()`
- **HandoffsService**: `getQueue()`, `getById()`, `getBySessionToken()`, `submitCustomerChoice()`, `accept()`, `complete()`, `getRepresentatives()`
- **WaitlistService**: `list()`, `add()`, `updateStatus()`
- **CallSessionsService**: `list()`, `create()`
- **BusinessSettingsService**: `get()`

---

## 5. STOMP/SockJS Realtime Integration (`src/app/core/backend/realtime.service.ts`)

The frontend uses `@stomp/stompjs` and `sockjs-client` wrapped in a `RealtimeService`.

| Method | Destination | Payload | Description |
| --- | --- | --- | --- |
| `watchDashboard()` | `/topic/dashboard` | `RealtimeDashboardEvent` | Staff broadcast: new reservations, waitlist updates, call events, handoffs |
| `watchHandoff(sessionToken)` | `/topic/handoff.{sessionToken}` | `CustomerHandoffRealtimeEvent` | Caller channel: realtime updates on queue position, wait time, rep acceptance |
| `watchVoice(sessionToken)` | `/topic/voice.{sessionToken}` | `AiChatResponse` | Turn response for voice turns |
| `publishVoice(message)` | `/app/voice.speak` | `AiChatRequest` | Send client transcribed voice turn |

---

## 6. Frontend Implementation Status

- [x] Environment/config-driven REST, realtime, and tenant settings.
- [x] Modular HTTP services (`ReservationsService`, `HandoffsService`, etc.) using `BackendApiService`.
- [x] Complete human handoff models and UI components.
- [x] Realtime STOMP integration via `RealtimeService`.
- [x] **Backend Availability & Slot Auto-Provisioning**: The backend automatically provisions on-demand slots for any valid booking time, preventing "Slot not found" / 404 errors.
- [x] Support for industry-neutral fields (`serviceName`, `staffMember`, `resourceName`, `bookableServices`).
