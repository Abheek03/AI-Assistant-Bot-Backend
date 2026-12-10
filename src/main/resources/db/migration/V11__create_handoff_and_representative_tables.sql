-- V11__create_handoff_and_representative_tables.sql
-- Aligned with Master Blueprint v3.2 and Supabase Postgres Best Practices:
-- 1. Create representatives table with status tracking and capacity limits
-- 2. Create handoff_requests table with full context, transcripts, AI summaries, and customer choices
-- 3. Provide indexes on all foreign keys and query paths
-- 4. Enable Row Level Security (RLS) with service_role access policies
-- 5. Seed default available representative for the default tenant

-- 1. Representatives Table
CREATE TABLE IF NOT EXISTS representatives (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    email TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'AVAILABLE' CHECK (status IN ('AVAILABLE', 'BUSY', 'OFFLINE')),
    active_handoff_count INT NOT NULL DEFAULT 0 CHECK (active_handoff_count >= 0),
    max_concurrent_chats INT NOT NULL DEFAULT 3 CHECK (max_concurrent_chats > 0),
    average_handle_time_seconds INT NOT NULL DEFAULT 300 CHECK (average_handle_time_seconds > 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_representative_tenant_email UNIQUE (tenant_id, email)
);

CREATE INDEX IF NOT EXISTS idx_representatives_tenant_id ON representatives(tenant_id);
CREATE INDEX IF NOT EXISTS idx_representatives_tenant_status ON representatives(tenant_id, status);

-- 2. Handoff Requests Table
CREATE TABLE IF NOT EXISTS handoff_requests (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    session_id UUID REFERENCES call_sessions(id) ON DELETE SET NULL,
    session_token TEXT NOT NULL,
    customer_name TEXT,
    customer_phone TEXT,
    customer_choice TEXT NOT NULL DEFAULT 'WAITING' CHECK (customer_choice IN ('WAITING', 'CALLBACK_REQUESTED', 'CANCELLED', 'CONNECTED')),
    status TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'CANCELLED')),
    priority INT NOT NULL DEFAULT 1,
    reason TEXT NOT NULL,
    customer_original_request TEXT,
    reservation_details JSONB DEFAULT '{}'::jsonb,
    actions_attempted JSONB DEFAULT '[]'::jsonb,
    unresolved_questions JSONB DEFAULT '[]'::jsonb,
    ai_summary TEXT,
    transcript JSONB DEFAULT '[]'::jsonb,
    assigned_representative_id UUID REFERENCES representatives(id) ON DELETE SET NULL,
    assigned_at TIMESTAMPTZ,
    resolved_at TIMESTAMPTZ,
    internal_notes TEXT,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_handoff_requests_tenant_id ON handoff_requests(tenant_id);
CREATE INDEX IF NOT EXISTS idx_handoff_requests_session_id ON handoff_requests(session_id);
CREATE INDEX IF NOT EXISTS idx_handoff_requests_assigned_rep ON handoff_requests(assigned_representative_id);
CREATE INDEX IF NOT EXISTS idx_handoff_requests_tenant_status_created ON handoff_requests(tenant_id, status, created_at);
CREATE INDEX IF NOT EXISTS idx_handoff_requests_session_token ON handoff_requests(session_token);
CREATE INDEX IF NOT EXISTS idx_handoff_requests_tenant_choice ON handoff_requests(tenant_id, customer_choice);

-- 3. Seed default representative for default tenant
INSERT INTO representatives (
    id, tenant_id, name, email, status, active_handoff_count, max_concurrent_chats, average_handle_time_seconds
) VALUES (
    '00000000-0000-0000-0000-000000000011',
    '00000000-0000-0000-0000-000000000001',
    'Sarah Jenkins',
    'sarah.jenkins@reception.ai',
    'AVAILABLE',
    0,
    3,
    300
) ON CONFLICT (tenant_id, email) DO NOTHING;

-- 4. Enable Row Level Security (RLS)
ALTER TABLE representatives ENABLE ROW LEVEL SECURITY;
ALTER TABLE handoff_requests ENABLE ROW LEVEL SECURITY;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_policies WHERE tablename = 'representatives' AND policyname = 'service_role_all_representatives'
    ) THEN
        CREATE POLICY service_role_all_representatives ON representatives FOR ALL TO postgres, service_role USING (true) WITH CHECK (true);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_policies WHERE tablename = 'handoff_requests' AND policyname = 'service_role_all_handoff_requests'
    ) THEN
        CREATE POLICY service_role_all_handoff_requests ON handoff_requests FOR ALL TO postgres, service_role USING (true) WITH CHECK (true);
    END IF;
END $$;
