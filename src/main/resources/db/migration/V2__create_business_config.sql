-- V2__create_business_config.sql
CREATE TABLE business_config (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    business_name TEXT NOT NULL,
    phone_number TEXT,
    timezone TEXT NOT NULL DEFAULT 'UTC',
    opening_time TIME NOT NULL DEFAULT '09:00:00',
    closing_time TIME NOT NULL DEFAULT '21:00:00',
    slot_interval_minutes INT NOT NULL DEFAULT 30,
    max_party_size INT NOT NULL DEFAULT 10,
    max_days_in_advance INT NOT NULL DEFAULT 30,
    policies_and_faq TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_business_config_tenant UNIQUE (tenant_id)
);

CREATE INDEX idx_business_config_tenant_id ON business_config(tenant_id);
