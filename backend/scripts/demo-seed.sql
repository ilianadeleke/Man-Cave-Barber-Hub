-- MCBH-80 (DEV-05): demo data for the Sprint Review.
--
-- Creates 6 services, 3 barbers with their weekly hours, the demo customer's profile, the login
-- links for the demo customer and the demo barber, 8 appointments (4 past, 3 upcoming, 1 cancelled)
-- and their invoices. Dates are relative to today in the shop's time zone, so the demo always has
-- past and upcoming visits.
--
-- Re-runnable: every demo row has a fixed ID. Running it again resets those rows to the values
-- below and never duplicates them. Visits the demo customer booked during a rehearsal are removed
-- too. Other rows (real bookings, other accounts) are left alone.
-- To take everything out again: demo-remove.sql (demo-seed.ps1 -Remove).
--
-- The Auth0 accounts are made by hand (docs/operations/demo-data.md). Their IDs and emails are
-- passed in, never written here:
--   psql -v customer_auth0_id=... -v customer_email=... -v barber_auth0_id=... -v barber_email=... -f demo-seed.sql
-- backend/scripts/demo-seed.ps1 reads them from backend/scripts/demo-accounts.env (not committed).

\set ON_ERROR_STOP on
\if :{?customer_auth0_id}
\else
\echo 'Missing -v customer_auth0_id=... (see docs/operations/demo-data.md)'
\quit
\endif
\if :{?customer_email}
\else
\echo 'Missing -v customer_email=...'
\quit
\endif
\if :{?barber_auth0_id}
\else
\echo 'Missing -v barber_auth0_id=...'
\quit
\endif
\if :{?barber_email}
\else
\echo 'Missing -v barber_email=...'
\quit
\endif
BEGIN;

CREATE TEMP TABLE demo_input (
    customer_auth0_id VARCHAR(128) NOT NULL CHECK (customer_auth0_id <> ''),
    customer_email    VARCHAR(254) NOT NULL CHECK (position('@' IN customer_email) > 1),
    barber_auth0_id   VARCHAR(128) NOT NULL CHECK (barber_auth0_id <> ''),
    barber_email      VARCHAR(254) NOT NULL CHECK (position('@' IN barber_email) > 1),
    today             DATE         NOT NULL
) ON COMMIT DROP;

INSERT INTO demo_input VALUES (
                                  trim(:'customer_auth0_id'), lower(trim(:'customer_email')),
                                  trim(:'barber_auth0_id'), lower(trim(:'barber_email')),
                                  (CURRENT_TIMESTAMP AT TIME ZONE 'America/Toronto')::date
                              );

-- ---------------------------------------------------------------- catalog: services
INSERT INTO catalog.services (service_id, name, description, category, duration_minutes, price, is_active, badge, price_from)
VALUES
    ('de5e0000-0000-4000-8000-000000000001', 'Haircut', 'Classic cut, wash and style.', 'HAIRCUT', 30, 35.00, TRUE, 'Popular', FALSE),
    ('de5e0000-0000-4000-8000-000000000002', 'Haircut and Beard', 'Full cut with a beard shape-up.', 'PACKAGE', 60, 50.00, TRUE, NULL, FALSE),
    ('de5e0000-0000-4000-8000-000000000003', 'Beard cut', 'Beard trim and line-up with a hot towel.', 'BEARD', 30, 30.00, TRUE, NULL, FALSE),
    ('de5e0000-0000-4000-8000-000000000004', 'Scissors cut', 'Longer styles, cut with scissors only.', 'HAIRCUT', 45, 50.00, TRUE, NULL, FALSE),
    ('de5e0000-0000-4000-8000-000000000005', 'Kids cut', 'For kids 12 and under.', 'KIDS', 30, 22.50, TRUE, NULL, FALSE),
    ('de5e0000-0000-4000-8000-000000000006', 'Hot towel shave', 'Straight razor shave with hot towels.', 'SHAVE', 45, 40.00, TRUE, 'New', FALSE)
    ON CONFLICT (service_id) DO UPDATE SET
    name = EXCLUDED.name, description = EXCLUDED.description, category = EXCLUDED.category,
                                    duration_minutes = EXCLUDED.duration_minutes, price = EXCLUDED.price, is_active = TRUE,
                                    badge = EXCLUDED.badge, price_from = EXCLUDED.price_from;

-- ---------------------------------------------------------------- barbers, their services and hours
INSERT INTO barbers.barbers (barber_id, first_name, last_name, email, phone_number, barber_percentage,
                             shop_percentage, barber_status, bio, profile_photo_url)
VALUES
    ('deba0000-0000-4000-8000-000000000001', 'Marco', 'Rossi', 'marco.demo@example.com', '+15145550101', 60, 40, 'ACTIVE',
     'Fades and tapers. 8 years behind the chair.', NULL),
    ('deba0000-0000-4000-8000-000000000002', 'Karim', 'Haddad', 'karim.demo@example.com', '+15145550102', 55, 45, 'ACTIVE',
     'Scissor cuts and curls.', NULL),
    ('deba0000-0000-4000-8000-000000000003', 'Sam', 'Tremblay', 'sam.demo@example.com', '+15145550103', 60, 40, 'ACTIVE',
     'Beard specialist and hot towel shaves.', NULL)
    ON CONFLICT (barber_id) DO UPDATE SET
    first_name = EXCLUDED.first_name, last_name = EXCLUDED.last_name, email = EXCLUDED.email,
                                   phone_number = EXCLUDED.phone_number, barber_percentage = EXCLUDED.barber_percentage,
                                   shop_percentage = EXCLUDED.shop_percentage, barber_status = 'ACTIVE', bio = EXCLUDED.bio;

-- Marco's contact email is the barber test account's email, so his cancellation emails reach the team.
UPDATE barbers.barbers SET email = (SELECT barber_email FROM demo_input)
WHERE barber_id = 'deba0000-0000-4000-8000-000000000001';

DELETE FROM barbers.barber_services WHERE barber_id::text LIKE 'deba0000-%';
INSERT INTO barbers.barber_services (barber_id, service_id) VALUES
                                                                ('deba0000-0000-4000-8000-000000000001', 'de5e0000-0000-4000-8000-000000000001'),
                                                                ('deba0000-0000-4000-8000-000000000001', 'de5e0000-0000-4000-8000-000000000002'),
                                                                ('deba0000-0000-4000-8000-000000000001', 'de5e0000-0000-4000-8000-000000000003'),
                                                                ('deba0000-0000-4000-8000-000000000001', 'de5e0000-0000-4000-8000-000000000005'),
                                                                ('deba0000-0000-4000-8000-000000000002', 'de5e0000-0000-4000-8000-000000000001'),
                                                                ('deba0000-0000-4000-8000-000000000002', 'de5e0000-0000-4000-8000-000000000004'),
                                                                ('deba0000-0000-4000-8000-000000000002', 'de5e0000-0000-4000-8000-000000000005'),
                                                                ('deba0000-0000-4000-8000-000000000003', 'de5e0000-0000-4000-8000-000000000002'),
                                                                ('deba0000-0000-4000-8000-000000000003', 'de5e0000-0000-4000-8000-000000000003'),
                                                                ('deba0000-0000-4000-8000-000000000003', 'de5e0000-0000-4000-8000-000000000006');

-- Hours inside the shop's hours (Mon-Fri 9-19, Sat 9-17, Sunday closed). 1 = Monday.
DELETE FROM barbers.barber_time_off WHERE barber_id::text LIKE 'deba0000-%';
DELETE FROM barbers.barber_working_days WHERE barber_id::text LIKE 'deba0000-%';
INSERT INTO barbers.barber_working_days (working_day_id, barber_id, day_of_week, start_time, end_time, break_start, break_end)
SELECT gen_random_uuid(), d.barber_id::uuid, d.day, d.start_time, d.end_time, d.break_start, d.break_end
FROM (VALUES
          -- Marco: Monday to Friday 9-17, lunch 12-13
          ('deba0000-0000-4000-8000-000000000001', 1, TIME '09:00', TIME '17:00', TIME '12:00', TIME '13:00'),
          ('deba0000-0000-4000-8000-000000000001', 2, TIME '09:00', TIME '17:00', TIME '12:00', TIME '13:00'),
          ('deba0000-0000-4000-8000-000000000001', 3, TIME '09:00', TIME '17:00', TIME '12:00', TIME '13:00'),
          ('deba0000-0000-4000-8000-000000000001', 4, TIME '09:00', TIME '17:00', TIME '12:00', TIME '13:00'),
          ('deba0000-0000-4000-8000-000000000001', 5, TIME '09:00', TIME '17:00', TIME '12:00', TIME '13:00'),
          -- Karim: Tuesday to Friday 11-19, Saturday 9-17
          ('deba0000-0000-4000-8000-000000000002', 2, TIME '11:00', TIME '19:00', NULL, NULL),
          ('deba0000-0000-4000-8000-000000000002', 3, TIME '11:00', TIME '19:00', NULL, NULL),
          ('deba0000-0000-4000-8000-000000000002', 4, TIME '11:00', TIME '19:00', NULL, NULL),
          ('deba0000-0000-4000-8000-000000000002', 5, TIME '11:00', TIME '19:00', NULL, NULL),
          ('deba0000-0000-4000-8000-000000000002', 6, TIME '09:00', TIME '17:00', NULL, NULL),
          -- Sam: Monday, Wednesday, Friday and Saturday 9-17
          ('deba0000-0000-4000-8000-000000000003', 1, TIME '09:00', TIME '17:00', NULL, NULL),
          ('deba0000-0000-4000-8000-000000000003', 3, TIME '09:00', TIME '17:00', NULL, NULL),
          ('deba0000-0000-4000-8000-000000000003', 5, TIME '09:00', TIME '17:00', NULL, NULL),
          ('deba0000-0000-4000-8000-000000000003', 6, TIME '09:00', TIME '17:00', NULL, NULL)
     ) AS d (barber_id, day, start_time, end_time, break_start, break_end);

-- ---------------------------------------------------------------- customers: profile and login links
-- The demo customer's profile. Its login link uses the Auth0 ID passed in.
INSERT INTO customers.customers (customer_id, first_name, last_name, phone_number, preferred_language, registered_on)
VALUES ('dec00000-0000-4000-8000-000000000001', 'Alex', 'Martin', '+15145550199', 'EN', DATE '2026-11-02')
    ON CONFLICT (customer_id) DO UPDATE SET
    first_name = EXCLUDED.first_name, last_name = EXCLUDED.last_name,
                                     phone_number = EXCLUDED.phone_number, preferred_language = EXCLUDED.preferred_language;

-- Demo login links left from other Auth0 IDs (a new tenant, a re-created user) are replaced.
DELETE FROM customers.user_accounts
WHERE user_id::text LIKE 'dec0a000-%'
  AND auth0_user_id NOT IN (SELECT customer_auth0_id FROM demo_input UNION SELECT barber_auth0_id FROM demo_input);

-- A login email already used by another Auth0 user would make the demo log in as the wrong person.
DO $$
DECLARE
input record;
BEGIN
SELECT * INTO STRICT input FROM demo_input;
IF EXISTS (SELECT 1 FROM customers.user_accounts u
               WHERE (u.email = input.customer_email AND u.auth0_user_id <> input.customer_auth0_id)
                  OR (u.email = input.barber_email AND u.auth0_user_id <> input.barber_auth0_id)) THEN
        RAISE EXCEPTION 'A demo email is already linked to another Auth0 user. Use the Auth0 ID shown in customers.user_accounts, or another email.';
END IF;
END $$;

INSERT INTO customers.user_accounts (user_id, auth0_user_id, email, role, linked_profile_id, is_active, created_at)
SELECT 'dec0a000-0000-4000-8000-000000000001', customer_auth0_id, customer_email, 'CUSTOMER',
       'dec00000-0000-4000-8000-000000000001', TRUE, CURRENT_TIMESTAMP
FROM demo_input
    ON CONFLICT (auth0_user_id) DO UPDATE SET
    email = EXCLUDED.email, role = 'CUSTOMER', linked_profile_id = EXCLUDED.linked_profile_id, is_active = TRUE;

-- The demo barber logs in as Marco.
INSERT INTO customers.user_accounts (user_id, auth0_user_id, email, role, linked_profile_id, is_active, created_at)
SELECT 'dec0a000-0000-4000-8000-000000000002', barber_auth0_id, barber_email, 'BARBER',
       'deba0000-0000-4000-8000-000000000001', TRUE, CURRENT_TIMESTAMP
FROM demo_input
    ON CONFLICT (auth0_user_id) DO UPDATE SET
    email = EXCLUDED.email, role = 'BARBER', linked_profile_id = EXCLUDED.linked_profile_id, is_active = TRUE;

-- ---------------------------------------------------------------- appointments
-- Days are counted from today. A visit that would fall on a Sunday (shop closed) moves to Monday,
-- and any day a barber doesn't work moves to that barber's next working day.
CREATE TEMP TABLE demo_visits ON COMMIT DROP AS
WITH wanted (appointment_id, invoice_id, invoice_suffix, barber_id, service_id, offset_days, start_time, status) AS (
    VALUES
        ('dea00000-0000-4000-8000-000000000001', 'de1e0000-0000-4000-8000-000000000001', 'DEMO-1', 'deba0000-0000-4000-8000-000000000001', 'de5e0000-0000-4000-8000-000000000001', -21, TIME '10:00', 'BOOKED'),
        ('dea00000-0000-4000-8000-000000000002', 'de1e0000-0000-4000-8000-000000000002', 'DEMO-2', 'deba0000-0000-4000-8000-000000000003', 'de5e0000-0000-4000-8000-000000000003', -14, TIME '14:00', 'BOOKED'),
        ('dea00000-0000-4000-8000-000000000003', 'de1e0000-0000-4000-8000-000000000003', 'DEMO-3', 'deba0000-0000-4000-8000-000000000002', 'de5e0000-0000-4000-8000-000000000004',  -7, TIME '15:30', 'BOOKED'),
        ('dea00000-0000-4000-8000-000000000004', 'de1e0000-0000-4000-8000-000000000004', 'DEMO-4', 'deba0000-0000-4000-8000-000000000001', 'de5e0000-0000-4000-8000-000000000002',  -3, TIME '09:00', 'BOOKED'),
        ('dea00000-0000-4000-8000-000000000005', NULL, NULL,                                        'deba0000-0000-4000-8000-000000000001', 'de5e0000-0000-4000-8000-000000000001',  -5, TIME '11:00', 'CANCELLED'),
        ('dea00000-0000-4000-8000-000000000006', 'de1e0000-0000-4000-8000-000000000006', 'DEMO-6', 'deba0000-0000-4000-8000-000000000001', 'de5e0000-0000-4000-8000-000000000001',   3, TIME '10:00', 'BOOKED'),
        ('dea00000-0000-4000-8000-000000000007', 'de1e0000-0000-4000-8000-000000000007', 'DEMO-7', 'deba0000-0000-4000-8000-000000000003', 'de5e0000-0000-4000-8000-000000000006',   8, TIME '13:00', 'BOOKED'),
        ('dea00000-0000-4000-8000-000000000008', 'de1e0000-0000-4000-8000-000000000008', 'DEMO-8', 'deba0000-0000-4000-8000-000000000002', 'de5e0000-0000-4000-8000-000000000004',  15, TIME '16:00', 'BOOKED')
)
SELECT w.appointment_id::uuid AS appointment_id, w.invoice_id::uuid AS invoice_id, w.invoice_suffix,
       w.barber_id::uuid AS barber_id, w.service_id::uuid AS service_id, w.status, w.start_time,
       (SELECT min(candidate) FROM generate_series(i.today + w.offset_days, i.today + w.offset_days + 6, INTERVAL '1 day') AS g(candidate_ts),
                                   LATERAL (SELECT candidate_ts::date AS candidate) c
        WHERE EXISTS (SELECT 1 FROM barbers.barber_working_days wd
                      WHERE wd.barber_id = w.barber_id::uuid
            AND wd.day_of_week = extract(isodow FROM c.candidate))) AS appointment_date
FROM wanted w CROSS JOIN demo_input i;

-- Reset the demo customer's visits: the demo ones, and the ones booked during a rehearsal (random IDs).
DELETE FROM billing.invoices
WHERE invoice_id::text LIKE 'de1e0000-%'
   OR customer_sub = (SELECT customer_auth0_id FROM demo_input);
DELETE FROM appointments.appointments
WHERE appointment_id::text LIKE 'dea00000-%'
   OR customer_sub = (SELECT customer_auth0_id FROM demo_input);

INSERT INTO appointments.appointments (appointment_id, customer_sub, barber_id, barber_name, service_id, service_name,
                                       price, duration_minutes, appointment_date, start_time, end_time, status,
                                       created_at, cancelled_at)
SELECT v.appointment_id, i.customer_auth0_id, v.barber_id, b.first_name || ' ' || b.last_name, v.service_id, s.name,
       s.price, s.duration_minutes, v.appointment_date, v.start_time,
       v.start_time + make_interval(mins => s.duration_minutes), v.status,
       (v.appointment_date - 5)::timestamp AT TIME ZONE 'America/Toronto',
        CASE WHEN v.status = 'CANCELLED' THEN (v.appointment_date - 2)::timestamp AT TIME ZONE 'America/Toronto' END
FROM demo_visits v
    CROSS JOIN demo_input i
    JOIN barbers.barbers b ON b.barber_id = v.barber_id
    JOIN catalog.services s ON s.service_id = v.service_id;

-- ---------------------------------------------------------------- invoices (made when a visit is booked)
INSERT INTO billing.invoices (invoice_id, invoice_number, appointment_id, customer_sub, customer_name, customer_email,
                              language, appointment_date, start_time, duration_minutes, barber_name, service_name,
                              price, gst_rate, qst_rate, gst_amount, qst_amount, total, shop_name, shop_email,
                              shop_phone, shop_address, gst_number, qst_number, note, email_status, email_sent_at,
                              created_at)
SELECT v.invoice_id, st.invoice_prefix || v.invoice_suffix, a.appointment_id, a.customer_sub, 'Alex Martin',
       i.customer_email, 'EN', a.appointment_date, a.start_time, a.duration_minutes, a.barber_name, a.service_name,
       a.price, st.gst_rate, st.qst_rate,
       round(a.price * st.gst_rate / 100, 2), round(a.price * st.qst_rate / 100, 2),
       a.price + round(a.price * st.gst_rate / 100, 2) + round(a.price * st.qst_rate / 100, 2),
       st.business_name, st.email, st.phone,
       st.street || ', ' || st.city || ', ' || st.province || ' ' || st.postal_code,
       st.gst_number, st.qst_number, st.invoice_note, 'SENT', a.created_at, a.created_at
FROM demo_visits v
         JOIN appointments.appointments a ON a.appointment_id = v.appointment_id
         CROSS JOIN demo_input i
         CROSS JOIN billing.shop_billing_settings st
WHERE v.invoice_id IS NOT NULL AND st.id = 1;

-- ---------------------------------------------------------------- summary
SELECT a.appointment_date AS date, to_char(a.start_time, 'HH24:MI') AS time, a.barber_name AS barber,
       a.service_name AS service, a.status,
       CASE WHEN a.appointment_date < i.today THEN 'past' ELSE 'upcoming' END AS "when"
FROM appointments.appointments a CROSS JOIN demo_input i
WHERE a.appointment_id::text LIKE 'dea00000-%'
ORDER BY a.appointment_date;

COMMIT;