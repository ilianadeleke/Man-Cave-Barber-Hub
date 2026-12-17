-- Operator-only reconciliation for a verified existing Auth0 BARBER and an active profile.
-- Run using psql -v auth0_id=... -v login_email=... -v barber_id=... -f this-file.
\set ON_ERROR_STOP on
BEGIN;

CREATE TEMP TABLE legacy_barber_link_input (
    auth0_id varchar(128) NOT NULL CHECK (auth0_id <> '' AND auth0_id !~ '[[:space:][:cntrl:]]'),
    login_email varchar(254) NOT NULL CHECK (position('@' IN login_email) > 1),
    barber_id uuid NOT NULL
) ON COMMIT DROP;

INSERT INTO legacy_barber_link_input VALUES (
    :'auth0_id', lower(trim(:'login_email')), :'barber_id'::uuid
);

-- Serialize reconciliation with other writes to the account table. No account is overwritten.
LOCK TABLE customers.user_accounts IN SHARE ROW EXCLUSIVE MODE;

DO $$
DECLARE
    link_input record;
BEGIN
    SELECT * INTO STRICT link_input FROM legacy_barber_link_input;
    PERFORM 1 FROM barbers.barbers b
        WHERE b.barber_id = link_input.barber_id AND b.barber_status = 'ACTIVE'
        FOR UPDATE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Target barber does not exist or is inactive';
    END IF;

    IF EXISTS (
        SELECT 1 FROM customers.user_accounts u
        WHERE u.auth0_user_id = link_input.auth0_id
           OR lower(u.email) = link_input.login_email
           OR u.linked_profile_id = link_input.barber_id
    ) THEN
        IF EXISTS (
            SELECT 1 FROM customers.user_accounts u
            WHERE u.auth0_user_id = link_input.auth0_id
              AND u.email = link_input.login_email
              AND u.linked_profile_id = link_input.barber_id
              AND u.role = 'BARBER' AND u.is_active
        ) AND NOT EXISTS (
            SELECT 1 FROM customers.user_accounts u
            WHERE (u.auth0_user_id = link_input.auth0_id
                OR lower(u.email) = link_input.login_email
                OR u.linked_profile_id = link_input.barber_id)
              AND NOT (u.auth0_user_id = link_input.auth0_id
                AND u.email = link_input.login_email
                AND u.linked_profile_id IS NOT DISTINCT FROM link_input.barber_id
                AND u.role = 'BARBER' AND u.is_active)
        ) THEN
            RAISE NOTICE 'Existing active link is unchanged';
            RETURN;
        END IF;
        RAISE EXCEPTION 'Conflicting account, email or profile link; no changes made';
    END IF;

    INSERT INTO customers.user_accounts (
        user_id, auth0_user_id, email, role, linked_profile_id, is_active, created_at
    ) VALUES (
        gen_random_uuid(), link_input.auth0_id, link_input.login_email,
        'BARBER', link_input.barber_id, TRUE, CURRENT_TIMESTAMP
    );
    RAISE NOTICE 'Existing barber account linked';
END $$;
COMMIT;
