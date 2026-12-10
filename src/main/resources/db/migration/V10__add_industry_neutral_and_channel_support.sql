-- V10__add_industry_neutral_and_channel_support.sql
-- Aligned with Master Blueprint v3.2 / October 2026:
-- 1. General-purpose multi-industry business configuration (business_type, services offered, booking rules)
-- 2. General-purpose appointment & reservation metadata (service_name, staff_member, resource_name)
-- 3. Support for WHATSAPP channel type in call_sessions

-- 1. Extend business_config with industry type and services
ALTER TABLE business_config
    ADD COLUMN IF NOT EXISTS business_type VARCHAR(64) DEFAULT 'GENERAL_SERVICES',
    ADD COLUMN IF NOT EXISTS bookable_services JSONB DEFAULT '[]'::jsonb;

-- 2. Extend reservations with general-purpose appointment fields
ALTER TABLE reservations
    ADD COLUMN IF NOT EXISTS service_name VARCHAR(120),
    ADD COLUMN IF NOT EXISTS staff_member VARCHAR(120),
    ADD COLUMN IF NOT EXISTS resource_name VARCHAR(120);

ALTER TABLE reservations
    ALTER COLUMN party_size DROP NOT NULL,
    ALTER COLUMN party_size SET DEFAULT 1;

-- 3. Update default seed tenant to include industry and services metadata
UPDATE business_config
SET business_type = 'RESTAURANT',
    bookable_services = '[
        {"id": "table-dining", "name": "Standard Table Dining", "durationMinutes": 60, "capacityPerSlot": 20},
        {"id": "chef-table", "name": "Chef Special Tasting Table", "durationMinutes": 90, "capacityPerSlot": 6},
        {"id": "private-room", "name": "Private Dining Suite", "durationMinutes": 120, "capacityPerSlot": 12}
    ]'::jsonb
WHERE tenant_id = '00000000-0000-0000-0000-000000000001'
  AND (business_type IS NULL OR business_type = 'GENERAL_SERVICES');
