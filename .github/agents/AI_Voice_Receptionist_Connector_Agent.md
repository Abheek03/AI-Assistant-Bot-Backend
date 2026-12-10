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
   - **Full Context & Transcript Preservation**: Handoff requests now retain full conversation transcripts, AI summaries, actions attempted, unresolved questions, and customer details.
   - **Representative Management**: Representatives table tracks status (`AVAILABLE`, `BUSY`, `OFFLINE`), active workload count, max concurrent chats, and average handle time.
   - **Queue & Waiting Time Estimation**: Dynamic calculation of estimated wait time, queue position, and staff availability.
   - **Customer Choice Support**: Customers can choose to **Wait in queue** (`WAITING`), **Request a callback** (`CALLBACK_REQUESTED`), or **Cancel handoff** (`CANCELLED`).
   - **Representative Workflow**: Staff can view the queue, accept incoming handoffs (`POST /api/v1/handoffs/{id}/accept`), and mark handoffs resolved with internal notes (`POST /api/v1/handoffs/{id}/complete`).
   - **Dual Realtime Handoff Notifications**:
     - Staff dashboard receives `HANDOFF_CREATED` and `HANDOFF_UPDATED` on `/topic/dashboard`.
     - End-user caller receives dedicated handoff updates on `/topic/handoff.{sessionToken}` (e.g. queue movement, rep connection, waiting time updates).

4. **Expanded AI Tool Declarations**:
   - New tool: **`discover_services`** enables the AI to inspect and describe bookable offerings for the active tenant.
   - Updated tools: `check_availability`, `create_reservation`, and `modify_reservation` accept `serviceName`, `staffMember`, and `resourceName`.
   - Updated tool: **`request_human_handoff`** directly creates a structured handoff request linked to the active call session, records the initial summary/context, calculates waiting time, and notifies staff and customer channels.

5. **Multi-Channel Call Sessions**:
   - `CallSession.ChannelType` includes:
     - `BROWSER_VOICE`: WebRTC / browser speech recognition demo.
     - `WEB_CHAT`: Embedded customer chat widget.
     - `PHONE_TWILIO`: Inbound PSTN phone call.
     - `WHATSAPP`: Inbound WhatsApp Business Platform text conversation.

6. **Layered Architecture, Validation & OpenAPI 3.0**:
   - Production layered architecture: controllers, services, repositories, domain entities, DTO converters, requests, and responses.
   - Input validation with `@Valid` on all POST/PATCH/PUT endpoints.
   - OpenAPI / Swagger 3.0 documentation available at `/swagger-ui/index.html` and `/v3/api-docs`.
   - Dedicated health endpoint at `GET /api/v1/health` returning `UP` and ISO timestamps.

---

# SECTION B: FRONTEND CLIENT INTEGRATION SPECIFICATION

## Mission

Build the Angular client integration for the AI Voice Receptionist. The frontend provides a browser demo and staff-facing views; the Spring Boot backend remains authoritative for reservation rules, availability, tenant selection, AI tool execution, handoff orchestration, and persistence.

Do not connect Angular directly to Supabase or put database credentials, Groq/Gemini credentials, or service-role keys in frontend code.

### Product features the frontend supports

- Browser-based natural-language receptionist and FAQ interaction with sub-second response times.
- Industry-neutral appointment and reservation booking (medical, salon, consultation, repair, dining).
- Reservation availability lookup, creation, modification, and cancellation.
- Alternative-time display and waitlist signup/status management.
- Complete AI-to-human handoff flow:
  - Realtime queue position and estimated wait time display.
  - Customer choice options: "Wait in Queue", "Request a Callback", or "Cancel Request".
  - Staff handoff queue dashboard with transcript, AI summary, actions attempted, and accept/resolve actions.
  - Staff representative availability switcher (`AVAILABLE`, `BUSY`, `OFFLINE`).
- Staff dashboard with reservation, waitlist, call-session, and handoff live events via WebSocket/STOMP.
- Browser voice demo using browser speech recognition and speech synthesis where supported.
- Loading, empty, validation, connection, and API-error states for every user-facing workflow.

---

## 1. Runtime and environment configuration

| Component | Local development | Deployment |
| --- | --- | --- |
| Angular dev server | `http://localhost:4200` (typical) | Frontend hosting origin |
| REST base path | `/api/v1` through the dev proxy, or `http://localhost:8080/api/v1` directly | Configure the deployed backend URL or use same-origin routing |
| SockJS endpoint | `/ws` through the dev proxy, or `http://localhost:8080/ws` directly | Configure the deployed backend URL or use same-origin routing |
| Swagger UI | `http://localhost:8080/swagger-ui/index.html` (or `/swagger-ui.html`) | `{backend-origin}/swagger-ui/index.html` |
| OpenAPI JSON | `http://localhost:8080/v3/api-docs` | `{backend-origin}/v3/api-docs` |
| Backend health | `http://localhost:8080/api/v1/health` | `{backend-origin}/api/v1/health` |

Example environment values:

```typescript
export const environment = {
  apiBaseUrl: '/api/v1',
  realtimeUrl: '/ws',
  tenantId: '00000000-0000-0000-0000-000000000001',
};
```

### Angular development proxy

```json
{
  "/api": {
    "target": "http://localhost:8080",
    "secure": false,
    "changeOrigin": true
  },
  "/ws": {
    "target": "http://localhost:8080",
    "secure": false,
    "changeOrigin": true,
    "ws": true
  }
}
```

---

## 2. REST API contract

All paths below are relative to `{apiBaseUrl}` (normally `/api/v1`). Send and accept JSON. Java `LocalDate` values use `YYYY-MM-DD`; `LocalTime` values are returned as `HH:mm:ss` and may be sent as `HH:mm` or `HH:mm:ss`; timestamps use ISO-8601 strings.

### Health

#### `GET /health`
Returns `{ "status": "UP", "checkedAt": "2026-10-15T10:00:00Z" }`.

### AI conversation

#### `POST /ai/chat` — send a text or transcribed voice turn

Request:

```json
{
  "tenantId": "00000000-0000-0000-0000-000000000001",
  "sessionToken": "sess-example",
  "message": "Do you have an opening for a dental cleaning tomorrow at 2 PM?"
}
```

Response (`200 OK`):

```json
{
  "sessionToken": "sess-example",
  "reply": "We have an opening at 2:00 PM with Dr. Smith. Would you like me to book that for you?",
  "handoffRequired": false
}
```

### Availability

#### `GET /availability`

Query parameters: `date` (required, `YYYY-MM-DD`), `time` (optional, `HH:mm`), `partySize` (optional, defaults to `1`), `tenantId` (optional).

Response (`200 OK`):

```json
{
  "available": false,
  "date": "2026-10-15",
  "requestedTime": "14:00:00",
  "partySize": 1,
  "availableSlots": [
    { "startTime": "14:30:00", "endTime": "15:00:00", "remainingCapacity": 4 }
  ],
  "alternativeTimes": ["14:30:00", "15:30:00"],
  "waitlistSuggested": true,
  "message": "Requested slot is unavailable."
}
```

### Reservations & Appointments

#### `POST /reservations` — create

Request fields:
- `tenantId?`: UUID
- `customerName`: string (required)
- `customerPhone`: string (required)
- `customerEmail?`: string
- `reservationDate`: string (`YYYY-MM-DD`, required)
- `reservationTime`: string (`HH:mm`, required)
- `partySize?`: integer (defaults to 1)
- `serviceName?`: string (e.g. "Dental Checkup", "Hair Styling", "Consultation")
- `staffMember?`: string (optional specialist / staff)
- `resourceName?`: string (optional chair, room, or table)
- `specialNotes?`: string

Returns `201 Created` with `ReservationResponse`.

#### `GET /reservations` — list
Optional query parameters: `tenantId`, `date=YYYY-MM-DD`, `phone`.

#### `GET /reservations/{confirmationCode}` — retrieve one
Returns one `ReservationResponse`.

#### `PATCH /reservations/{confirmationCode}` — update
Allows rescheduling dates, times, service names, staff assignments, or party size.

#### `DELETE /reservations/{confirmationCode}` — cancel
Returns `ReservationResponse` with status `CANCELLED`.

### Waitlist / Callback List

#### `POST /waitlist` — add a client
Request fields: `tenantId?`, `customerName`, `customerPhone`, `customerEmail?`, `requestedDate`, `requestedTime`, `partySize?`, `notes?`. Returns `201 Created` with status `WAITING`.

#### `GET /waitlist` — list
Returns active `WAITING` entries.

#### `PATCH /waitlist/{id}/status` — update status
Query parameter `status`: `WAITING`, `NOTIFIED`, `CONVERTED`, `EXPIRED`, `CANCELLED`.

### Business Configuration

#### `GET /config`
Returns business name, business type, bookable services array, operating hours, slot intervals, advance booking window, and policies/FAQs.

### Call Sessions

#### `POST /calls/session` — start session
Request body: `tenantId?`, `callerPhone?`, `channel?` (`BROWSER_VOICE`, `WEB_CHAT`, `PHONE_TWILIO`, `WHATSAPP`). Returns `200 OK` with `sessionToken`.

#### `GET /calls` — list sessions
Returns recent call sessions and conversation transcripts for staff view.

### AI-to-Human Handoff & Representative Management

#### `POST /handoffs` — create or initialize handoff
Request body:
```json
{
  "tenantId": "00000000-0000-0000-0000-000000000001",
  "sessionToken": "sess-example",
  "reason": "Customer needs medical insurance clarification",
  "customerName": "Jane Doe",
  "customerPhone": "+15551234567",
  "customerOriginalRequest": "Can I use BlueCross insurance?",
  "reservationDetails": {},
  "actionsAttempted": ["Checked FAQ for insurance"],
  "unresolvedQuestions": ["Is BlueCross PPO covered?"],
  "aiSummary": "Customer wants to confirm insurance coverage."
}
```
Returns `200 OK` with `HandoffResponse` containing `waitingTime` estimate and queue status.

#### `GET /handoffs/session/{sessionToken}` — get customer handoff status
Returns `HandoffResponse` with estimated wait seconds, display message, queue position, and representative availability.

#### `POST /handoffs/session/{sessionToken}/choice` — submit customer choice
Allows the customer to choose between waiting, receiving a callback, or cancelling:
```json
{
  "choice": "WAITING", 
  "callbackPhone": "+15551234567",
  "customerName": "Jane Doe"
}
```
Valid choices: `WAITING` (or `WAIT`), `CALLBACK_REQUESTED` (or `CALLBACK`), `CANCELLED` (or `CANCEL`).

#### `GET /handoffs/queue` — staff queue
Query parameters: `tenantId?`, `status?` (`PENDING`, `ASSIGNED`, `IN_PROGRESS`, `RESOLVED`, `CANCELLED`), `choice?` (`WAITING`, `CALLBACK_REQUESTED`, `CANCELLED`, `CONNECTED`).
Returns `HandoffResponse[]` ordered by priority and creation time.

#### `GET /handoffs/{id}` — detailed handoff view
Returns full handoff record including complete conversation transcript, actions attempted, unresolved questions, and AI summary.

#### `POST /handoffs/{id}/accept` — representative accepts handoff
Query parameters: `representativeId` (UUID, required), `tenantId?`.
Assigns the representative, sets status to `IN_PROGRESS`, increments rep workload, and notifies customer and staff dashboards.

#### `POST /handoffs/{id}/complete` — representative marks resolved
Query parameters: `tenantId?`. Request body: `{ "internalNotes": "Customer insurance verified and confirmed." }`.
Sets status to `RESOLVED`, decrements representative workload, records resolution timestamp.

#### `GET /handoffs/representatives` — list representatives
Query parameters: `tenantId?`.
Returns list of representatives with their current status (`AVAILABLE`, `BUSY`, `OFFLINE`), active handoff counts, and capacities.

#### `PUT /handoffs/representatives/{id}/status` — update rep availability
Request body: `{ "status": "AVAILABLE" }` (or `BUSY`, `OFFLINE`).

---

## 3. TypeScript API Models (`src/app/core/models/ai-receptionist.models.ts`)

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
  tenantId?: string;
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
  partySize?: number;
}

export interface CreateReservationRequest {
  tenantId?: string;
  customerName: string;
  customerPhone: string;
  customerEmail?: string;
  reservationDate: string;
  reservationTime: string;
  partySize?: number;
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

export type ReservationStatus =
  | 'PENDING'
  | 'CONFIRMED'
  | 'CANCELLED'
  | 'COMPLETED'
  | 'NO_SHOW';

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

export type WaitlistStatus =
  | 'WAITING'
  | 'NOTIFIED'
  | 'CONVERTED'
  | 'EXPIRED'
  | 'CANCELLED';

export interface AddToWaitlistRequest {
  tenantId?: string;
  customerName: string;
  customerPhone: string;
  customerEmail?: string;
  requestedDate: string;
  requestedTime: string;
  partySize?: number;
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

export type CallChannel = 'BROWSER_VOICE' | 'WEB_CHAT' | 'PHONE_TWILIO' | 'WHATSAPP';
export type CallStatus = 'ACTIVE' | 'COMPLETED' | 'TRANSFERRED_HANDOFF' | 'FAILED';

export interface CallTranscriptEntry {
  role: string;
  text: string;
  time?: number;
  timestamp?: string;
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

export interface CreateCallSessionRequest {
  tenantId?: string;
  callerPhone?: string;
  channel?: CallChannel;
}

// --- Human Handoff & Representative Types ---

export type HandoffStatus =
  | 'PENDING'
  | 'ASSIGNED'
  | 'IN_PROGRESS'
  | 'RESOLVED'
  | 'CANCELLED';

export type CustomerChoice =
  | 'WAITING'
  | 'CALLBACK_REQUESTED'
  | 'CANCELLED'
  | 'CONNECTED';

export type RepresentativeStatus = 'AVAILABLE' | 'BUSY' | 'OFFLINE';

export interface WaitingTimeResponse {
  estimatedWaitSeconds?: number | null;
  displayMessage: string;
  queuePosition: number;
  availableRepresentatives: number;
  hasAvailableRepresentative: boolean;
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
  reservationDetails?: Record<string, unknown>;
  actionsAttempted?: string[];
  unresolvedQuestions?: string[];
  aiSummary?: string | null;
  transcript?: Array<Record<string, unknown>>;
  assignedRepresentativeId?: string | null;
  assignedRepresentativeName?: string | null;
  assignedAt?: string | null;
  resolvedAt?: string | null;
  internalNotes?: string | null;
  createdAt: string;
  updatedAt: string;
  waitingTime?: WaitingTimeResponse | null;
}

export interface CreateHandoffRequest {
  tenantId?: string;
  sessionToken: string;
  reason: string;
  customerName?: string;
  customerPhone?: string;
  customerOriginalRequest?: string;
  reservationDetails?: Record<string, unknown>;
  actionsAttempted?: string[];
  unresolvedQuestions?: string[];
  aiSummary?: string;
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

export interface UpdateRepresentativeStatusRequest {
  status: RepresentativeStatus;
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

## 4. Angular HTTP Service Pattern (`receptionist-api.service.ts`)

```typescript
import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  AddToWaitlistRequest,
  AiChatRequest,
  AiChatResponse,
  AvailabilityResponse,
  BusinessConfigResponse,
  CallSessionResponse,
  CheckAvailabilityRequest,
  CompleteHandoffRequest,
  CreateCallSessionRequest,
  CreateHandoffRequest,
  CreateReservationRequest,
  CustomerHandoffChoiceRequest,
  HandoffResponse,
  HealthResponse,
  RepresentativeResponse,
  ReservationResponse,
  UpdateRepresentativeStatusRequest,
  UpdateReservationRequest,
  WaitlistResponse,
} from '../models/ai-receptionist.models';

@Injectable({ providedIn: 'root' })
export class ReceptionistApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiBaseUrl;
  private readonly tenantId = environment.tenantId;

  // --- Health ---
  checkHealth(): Observable<HealthResponse> {
    return this.http.get<HealthResponse>(`${this.baseUrl}/health`);
  }

  // --- Availability ---
  checkAvailability(request: CheckAvailabilityRequest): Observable<AvailabilityResponse> {
    let params = new HttpParams().set('date', request.date);
    if (request.preferredTime) params = params.set('time', request.preferredTime);
    if (request.partySize) params = params.set('partySize', request.partySize);
    const tenantId = request.tenantId ?? this.tenantId;
    if (tenantId) params = params.set('tenantId', tenantId);
    return this.http.get<AvailabilityResponse>(`${this.baseUrl}/availability`, { params });
  }

  // --- Reservations ---
  createReservation(request: CreateReservationRequest): Observable<ReservationResponse> {
    return this.http.post<ReservationResponse>(`${this.baseUrl}/reservations`, {
      ...request,
      tenantId: request.tenantId ?? this.tenantId,
    });
  }

  getReservations(date?: string, phone?: string): Observable<ReservationResponse[]> {
    let params = new HttpParams();
    if (date) params = params.set('date', date);
    if (phone) params = params.set('phone', phone);
    if (this.tenantId) params = params.set('tenantId', this.tenantId);
    return this.http.get<ReservationResponse[]>(`${this.baseUrl}/reservations`, { params });
  }

  getReservation(code: string): Observable<ReservationResponse> {
    let params = new HttpParams();
    if (this.tenantId) params = params.set('tenantId', this.tenantId);
    return this.http.get<ReservationResponse>(
      `${this.baseUrl}/reservations/${encodeURIComponent(code)}`,
      { params },
    );
  }

  updateReservation(
    code: string,
    request: UpdateReservationRequest,
  ): Observable<ReservationResponse> {
    let params = new HttpParams();
    if (this.tenantId) params = params.set('tenantId', this.tenantId);
    return this.http.patch<ReservationResponse>(
      `${this.baseUrl}/reservations/${encodeURIComponent(code)}`,
      request,
      { params },
    );
  }

  cancelReservation(code: string): Observable<ReservationResponse> {
    let params = new HttpParams();
    if (this.tenantId) params = params.set('tenantId', this.tenantId);
    return this.http.delete<ReservationResponse>(
      `${this.baseUrl}/reservations/${encodeURIComponent(code)}`,
      { params },
    );
  }

  // --- Waitlist ---
  addToWaitlist(request: AddToWaitlistRequest): Observable<WaitlistResponse> {
    return this.http.post<WaitlistResponse>(`${this.baseUrl}/waitlist`, {
      ...request,
      tenantId: request.tenantId ?? this.tenantId,
    });
  }

  getWaitlist(date?: string): Observable<WaitlistResponse[]> {
    let params = new HttpParams();
    if (date) params = params.set('date', date);
    if (this.tenantId) params = params.set('tenantId', this.tenantId);
    return this.http.get<WaitlistResponse[]>(`${this.baseUrl}/waitlist`, { params });
  }

  updateWaitlistStatus(id: string, status: WaitlistResponse['status']): Observable<WaitlistResponse> {
    let params = new HttpParams().set('status', status);
    if (this.tenantId) params = params.set('tenantId', this.tenantId);
    return this.http.patch<WaitlistResponse>(
      `${this.baseUrl}/waitlist/${encodeURIComponent(id)}/status`,
      null,
      { params },
    );
  }

  // --- Business Config ---
  getBusinessConfig(): Observable<BusinessConfigResponse> {
    let params = new HttpParams();
    if (this.tenantId) params = params.set('tenantId', this.tenantId);
    return this.http.get<BusinessConfigResponse>(`${this.baseUrl}/config`, { params });
  }

  // --- Call Sessions ---
  createCallSession(
    request: CreateCallSessionRequest = { channel: 'BROWSER_VOICE' },
  ): Observable<CallSessionResponse> {
    return this.http.post<CallSessionResponse>(`${this.baseUrl}/calls/session`, {
      ...request,
      tenantId: request.tenantId ?? this.tenantId,
    });
  }

  getCallSessions(): Observable<CallSessionResponse[]> {
    let params = new HttpParams();
    if (this.tenantId) params = params.set('tenantId', this.tenantId);
    return this.http.get<CallSessionResponse[]>(`${this.baseUrl}/calls`, { params });
  }

  // --- AI Chat ---
  sendChatTurn(request: AiChatRequest): Observable<AiChatResponse> {
    return this.http.post<AiChatResponse>(`${this.baseUrl}/ai/chat`, {
      ...request,
      tenantId: request.tenantId ?? this.tenantId,
    });
  }

  // --- Human Handoff & Representative Management ---
  createHandoff(request: CreateHandoffRequest): Observable<HandoffResponse> {
    return this.http.post<HandoffResponse>(`${this.baseUrl}/handoffs`, {
      ...request,
      tenantId: request.tenantId ?? this.tenantId,
    });
  }

  getHandoffQueue(status?: string, choice?: string): Observable<HandoffResponse[]> {
    let params = new HttpParams();
    if (status) params = params.set('status', status);
    if (choice) params = params.set('choice', choice);
    if (this.tenantId) params = params.set('tenantId', this.tenantId);
    return this.http.get<HandoffResponse[]>(`${this.baseUrl}/handoffs/queue`, { params });
  }

  getHandoffById(id: string): Observable<HandoffResponse> {
    let params = new HttpParams();
    if (this.tenantId) params = params.set('tenantId', this.tenantId);
    return this.http.get<HandoffResponse>(`${this.baseUrl}/handoffs/${encodeURIComponent(id)}`, { params });
  }

  getHandoffBySessionToken(sessionToken: string): Observable<HandoffResponse> {
    return this.http.get<HandoffResponse>(`${this.baseUrl}/handoffs/session/${encodeURIComponent(sessionToken)}`);
  }

  submitCustomerChoice(sessionToken: string, request: CustomerHandoffChoiceRequest): Observable<HandoffResponse> {
    return this.http.post<HandoffResponse>(
      `${this.baseUrl}/handoffs/session/${encodeURIComponent(sessionToken)}/choice`,
      request
    );
  }

  acceptHandoff(id: string, representativeId: string): Observable<HandoffResponse> {
    let params = new HttpParams().set('representativeId', representativeId);
    if (this.tenantId) params = params.set('tenantId', this.tenantId);
    return this.http.post<HandoffResponse>(
      `${this.baseUrl}/handoffs/${encodeURIComponent(id)}/accept`,
      null,
      { params }
    );
  }

  completeHandoff(id: string, request?: CompleteHandoffRequest): Observable<HandoffResponse> {
    let params = new HttpParams();
    if (this.tenantId) params = params.set('tenantId', this.tenantId);
    return this.http.post<HandoffResponse>(
      `${this.baseUrl}/handoffs/${encodeURIComponent(id)}/complete`,
      request ?? {},
      { params }
    );
  }

  getRepresentatives(): Observable<RepresentativeResponse[]> {
    let params = new HttpParams();
    if (this.tenantId) params = params.set('tenantId', this.tenantId);
    return this.http.get<RepresentativeResponse[]>(`${this.baseUrl}/handoffs/representatives`, { params });
  }

  updateRepresentativeStatus(id: string, status: RepresentativeResponse['status']): Observable<RepresentativeResponse> {
    let params = new HttpParams();
    if (this.tenantId) params = params.set('tenantId', this.tenantId);
    return this.http.put<RepresentativeResponse>(
      `${this.baseUrl}/handoffs/representatives/${encodeURIComponent(id)}/status`,
      { status },
      { params }
    );
  }
}
```

---

## 5. STOMP/SockJS Realtime Integration

| Direction | Destination | Payload | Description |
| --- | --- | --- | --- |
| Subscribe | `/topic/dashboard` | `RealtimeDashboardEvent` | Staff broadcast: new reservations, waitlist updates, call events, handoffs |
| Subscribe | `/topic/handoff.{sessionToken}` | `CustomerHandoffRealtimeEvent` | Caller channel: realtime updates on queue position, wait time, rep acceptance |
| Subscribe | `/topic/voice.{sessionToken}` | `AiChatResponse` | Turn response for voice turns |
| Publish | `/app/voice.speak` | `AiChatRequest` | Send client transcribed voice turn |

The backend enables the simple broker for `/topic` and `/queue`, and uses `/app` as the application prefix. The STOMP endpoint is `/ws` with SockJS fallback.

### Voice publish payload (`/app/voice.speak`):

```json
{
  "tenantId": "00000000-0000-0000-0000-000000000001",
  "sessionToken": "sess-example",
  "message": "I would like to schedule an appointment."
}
```

### Dashboard event envelope (`/topic/dashboard`):

```json
{
  "type": "HANDOFF_CREATED",
  "timestamp": "2026-10-15T14:32:00Z",
  "data": {
    "id": "b3e34bcf-6ca0-4dc6-8097-9ff42cfaee41",
    "customerName": "Jane Doe",
    "reason": "Needs complex dental implant pricing",
    "status": "PENDING",
    "waitingTime": {
      "estimatedWaitSeconds": 180,
      "displayMessage": "~3 minutes",
      "queuePosition": 1,
      "hasAvailableRepresentative": true
    }
  }
}
```

### Customer handoff notification envelope (`/topic/handoff.{sessionToken}`):

```json
{
  "type": "HANDOFF_STATUS_CHANGE",
  "timestamp": "2026-10-15T14:32:05Z",
  "data": {
    "id": "b3e34bcf-6ca0-4dc6-8097-9ff42cfaee41",
    "sessionToken": "sess-example",
    "customerChoice": "WAITING",
    "status": "ASSIGNED",
    "assignedRepresentativeName": "Sarah Jenkins",
    "waitingTime": {
      "displayMessage": "Representative connected",
      "queuePosition": 0
    }
  }
}
```

---

## 6. Frontend Implementation Checklist

- [ ] Environment/config-driven REST, realtime, and tenant settings; dev proxy configured for `/api` and `/ws`.
- [ ] Shared TypeScript models aligned with industry-neutral appointment types, `serviceName`, `staffMember`, `resourceName`, and `businessType`.
- [ ] Complete human handoff models (`HandoffResponse`, `WaitingTimeResponse`, `RepresentativeResponse`, `CustomerHandoffChoiceRequest`).
- [ ] HTTP service covers health (`/health`), AI chat, availability, reservations, waitlist, business config, call sessions, and handoff endpoints (`/handoffs/**`).
- [ ] Supports rendering bookable services from `/config` for clinics, salons, consultancies, repairs, and dining.
- [ ] Reservation create/read/update/cancel views adapt to industry-neutral fields (e.g. service selection).
- [ ] Availability results, alternatives, and waitlist suggestion are displayed without client-side capacity math.
- [ ] Customer handoff interface:
  - Displays queue position and dynamic wait-time estimate when `[HANDOFF]` or `handoffRequired` occurs.
  - Offers choices: "Wait in Queue", "Request Callback" (with phone input), or "Cancel".
  - Subscribes to `/topic/handoff.{sessionToken}` for instant status updates when assigned to staff.
- [ ] Staff dashboard:
  - Queue view listing incoming handoffs, transcripts, AI summaries, and customer original requests.
  - Action buttons: "Accept Handoff" (assigns logged-in rep) and "Complete Handoff" (adds internal notes).
  - Representative status toggle (`AVAILABLE`, `BUSY`, `OFFLINE`).
  - Subscribes to `/topic/dashboard` for `HANDOFF_CREATED`, `HANDOFF_UPDATED`, `RESERVATION_*`, and `WAITLIST_*` events.
- [ ] Browser voice handles session creation, STOMP turn exchange, speech detection, text fallback, and human handoff transition.
- [ ] Validation, loading, empty, offline, conflict, and server-error states are visible and actionable.
- [ ] No Supabase/Groq/Gemini/service-role secrets or persistent business data are stored in frontend code.
