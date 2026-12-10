-- V9__enable_rls_and_security.sql
-- Adhering to Supabase Best Practices for RLS and Security

-- 1. Enable RLS on all persistent tables
ALTER TABLE tenants ENABLE ROW LEVEL SECURITY;
ALTER TABLE business_config ENABLE ROW LEVEL SECURITY;
ALTER TABLE availability_slots ENABLE ROW LEVEL SECURITY;
ALTER TABLE reservations ENABLE ROW LEVEL SECURITY;
ALTER TABLE waitlist ENABLE ROW LEVEL SECURITY;
ALTER TABLE call_sessions ENABLE ROW LEVEL SECURITY;

-- 2. Allow service_role / postgres (the Spring Boot backend) full operational access
-- This ensures the backend can execute its deterministic business logic, while direct
-- client/anon access is blocked unless explicit policies are granted.

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_policies WHERE tablename = 'tenants' AND policyname = 'service_role_all_tenants'
    ) THEN
        CREATE POLICY service_role_all_tenants ON tenants FOR ALL TO postgres, service_role USING (true) WITH CHECK (true);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_policies WHERE tablename = 'business_config' AND policyname = 'service_role_all_business_config'
    ) THEN
        CREATE POLICY service_role_all_business_config ON business_config FOR ALL TO postgres, service_role USING (true) WITH CHECK (true);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_policies WHERE tablename = 'availability_slots' AND policyname = 'service_role_all_availability_slots'
    ) THEN
        CREATE POLICY service_role_all_availability_slots ON availability_slots FOR ALL TO postgres, service_role USING (true) WITH CHECK (true);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_policies WHERE tablename = 'reservations' AND policyname = 'service_role_all_reservations'
    ) THEN
        CREATE POLICY service_role_all_reservations ON reservations FOR ALL TO postgres, service_role USING (true) WITH CHECK (true);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_policies WHERE tablename = 'waitlist' AND policyname = 'service_role_all_waitlist'
    ) THEN
        CREATE POLICY service_role_all_waitlist ON waitlist FOR ALL TO postgres, service_role USING (true) WITH CHECK (true);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_policies WHERE tablename = 'call_sessions' AND policyname = 'service_role_all_call_sessions'
    ) THEN
        CREATE POLICY service_role_all_call_sessions ON call_sessions FOR ALL TO postgres, service_role USING (true) WITH CHECK (true);
    END IF;
END $$;
