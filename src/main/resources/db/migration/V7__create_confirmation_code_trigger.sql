-- V7__create_confirmation_code_trigger.sql
-- Deterministic confirmation code generator trigger (e.g. RES-XXXXXX)

CREATE OR REPLACE FUNCTION generate_reservation_confirmation_code()
RETURNS TRIGGER AS $$
DECLARE
    candidate_code TEXT;
    code_exists BOOLEAN;
BEGIN
    -- If confirmation code is already provided, keep it
    IF NEW.confirmation_code IS NOT NULL AND NEW.confirmation_code <> '' THEN
        RETURN NEW;
    END IF;

    LOOP
        -- Generate 6 uppercase alphanumeric characters prefixed by 'RES-'
        candidate_code := 'RES-' || UPPER(SUBSTRING(MD5(RANDOM()::TEXT || CLOCK_TIMESTAMP()::TEXT) FROM 1 FOR 6));

        -- Check if it collides for the same tenant
        SELECT EXISTS (
            SELECT 1 FROM reservations
            WHERE tenant_id = NEW.tenant_id AND confirmation_code = candidate_code
        ) INTO code_exists;

        IF NOT code_exists THEN
            NEW.confirmation_code := candidate_code;
            EXIT;
        END IF;
    END LOOP;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_generate_reservation_confirmation_code
BEFORE INSERT ON reservations
FOR EACH ROW
EXECUTE FUNCTION generate_reservation_confirmation_code();
