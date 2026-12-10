-- V8__seed_default_tenant.sql
-- Default tenant for demo and initial integration testing

INSERT INTO tenants (id, name, slug)
VALUES ('00000000-0000-0000-0000-000000000001', 'Grand Bistro & Lounge', 'default-bistro')
ON CONFLICT (id) DO NOTHING;

INSERT INTO business_config (
    tenant_id,
    business_name,
    phone_number,
    timezone,
    opening_time,
    closing_time,
    slot_interval_minutes,
    max_party_size,
    max_days_in_advance,
    policies_and_faq
)
VALUES (
    '00000000-0000-0000-0000-000000000001',
    'Grand Bistro & Lounge',
    '+15551234567',
    'America/New_York',
    '11:00:00',
    '22:00:00',
    30,
    12,
    30,
    'Valet parking is available after 5 PM. Dress code is smart casual. Cancellations are free up to 2 hours prior to the reservation.'
)
ON CONFLICT (tenant_id) DO NOTHING;
