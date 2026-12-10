-- V3__create_availability_slots.sql
CREATE TABLE availability_slots (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    slot_date DATE NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    total_capacity INT NOT NULL DEFAULT 20,
    booked_count INT NOT NULL DEFAULT 0,
    is_blocked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_slot_tenant_date_time UNIQUE (tenant_id, slot_date, start_time),
    CONSTRAINT chk_booked_capacity CHECK (booked_count >= 0 AND booked_count <= total_capacity)
);

CREATE INDEX idx_availability_slots_tenant_date ON availability_slots(tenant_id, slot_date);
CREATE INDEX idx_availability_slots_tenant_lookup ON availability_slots(tenant_id, slot_date, is_blocked);
