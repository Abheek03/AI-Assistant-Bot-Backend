-- V6__create_call_sessions.sql
CREATE TABLE call_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    session_token TEXT NOT NULL UNIQUE,
    caller_phone TEXT,
    channel TEXT NOT NULL DEFAULT 'BROWSER_VOICE' CHECK (channel IN ('BROWSER_VOICE', 'PHONE_TWILIO', 'WEB_CHAT')),
    status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'COMPLETED', 'TRANSFERRED_HANDOFF', 'FAILED')),
    transcript JSONB DEFAULT '[]'::jsonb,
    intent TEXT,
    handoff_reason TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_call_sessions_tenant_status ON call_sessions(tenant_id, status);
CREATE INDEX idx_call_sessions_session_token ON call_sessions(session_token);
