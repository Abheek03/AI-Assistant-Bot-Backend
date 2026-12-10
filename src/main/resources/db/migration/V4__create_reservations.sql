-- V4__create_reservations.sql
CREATE TABLE reservations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,
    confirmation_code TEXT NOT NULL,
    customer_name TEXT NOT NULL,
    customer_phone TEXT NOT NULL,
    customer_email TEXT,
    reservation_date DATE NOT NULL,
    reservation_time TIME NOT NULL,
    party_size INT NOT NULL CHECK (party_size > 0),
    status TEXT NOT NULL DEFAULT 'CONFIRMED' CHECK (status IN ('PENDING', 'CONFIRMED', 'CANCELLED', 'COMPLETED', 'NO_SHOW')),
    special_notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_reservation_tenant_code UNIQUE (tenant_id, confirmation_code)
);

CREATE INDEX idx_reservations_tenant_date ON reservations(tenant_id, reservation_date);
CREATE INDEX idx_reservations_tenant_phone ON reservations(tenant_id, customer_phone);
CREATE INDEX idx_reservations_tenant_code ON reservations(tenant_id, confirmation_code);
CREATE INDEX idx_reservations_status ON reservations(tenant_id, status);
