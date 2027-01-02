-- MCBH-80 (DEV-05): remove all the demo data that demo-seed.sql loaded.
--
-- Deletes the demo services, barbers (with their hours, time off and services), the demo customer,
-- the demo login links, and every visit and invoice that belongs to them: the demo visits, the
-- visits the demo customer booked during a rehearsal, and any visit booked with a demo barber or a
-- demo service (those barbers and services no longer exist after this).
-- Nothing else is touched. It needs no parameters and is safe to run twice.
--
--   psql "$DATABASE_URL" -f backend/scripts/demo-remove.sql
--   .\backend\scripts\demo-seed.ps1 -Remove            (or -Remove -Target remote)
--
-- The Auth0 test users are not deleted: remove them in the Auth0 dashboard if you don't need them.

\set ON_ERROR_STOP on
BEGIN;

-- The Auth0 IDs of the demo logins, before their links are deleted.
CREATE TEMP TABLE demo_subjects ON COMMIT DROP AS
SELECT auth0_user_id FROM customers.user_accounts
WHERE user_id::text LIKE 'dec0a000-%'
   OR linked_profile_id::text LIKE 'dec00000-%'
   OR linked_profile_id::text LIKE 'deba0000-%';

CREATE TEMP TABLE demo_appointments ON COMMIT DROP AS
SELECT appointment_id FROM appointments.appointments
WHERE appointment_id::text LIKE 'dea00000-%'
   OR barber_id::text LIKE 'deba0000-%'
   OR service_id::text LIKE 'de5e0000-%'
   OR customer_sub IN (SELECT auth0_user_id FROM demo_subjects);

DELETE FROM billing.invoices
WHERE invoice_id::text LIKE 'de1e0000-%'
   OR appointment_id IN (SELECT appointment_id FROM demo_appointments);
DELETE FROM appointments.appointments WHERE appointment_id IN (SELECT appointment_id FROM demo_appointments);

DELETE FROM customers.user_accounts WHERE auth0_user_id IN (SELECT auth0_user_id FROM demo_subjects);
DELETE FROM customers.customers WHERE customer_id::text LIKE 'dec00000-%';

DELETE FROM barbers.barber_time_off WHERE barber_id::text LIKE 'deba0000-%';
DELETE FROM barbers.barber_working_days WHERE barber_id::text LIKE 'deba0000-%';
DELETE FROM barbers.barber_services WHERE barber_id::text LIKE 'deba0000-%' OR service_id::text LIKE 'de5e0000-%';
DELETE FROM barbers.barbers WHERE barber_id::text LIKE 'deba0000-%';

DELETE FROM catalog.services WHERE service_id::text LIKE 'de5e0000-%';

-- What is left of the demo (all zeros).
SELECT (SELECT count(*) FROM catalog.services WHERE service_id::text LIKE 'de5e0000-%') AS services,
       (SELECT count(*) FROM barbers.barbers WHERE barber_id::text LIKE 'deba0000-%') AS barbers,
       (SELECT count(*) FROM customers.customers WHERE customer_id::text LIKE 'dec00000-%') AS customers,
       (SELECT count(*) FROM appointments.appointments WHERE appointment_id::text LIKE 'dea00000-%') AS visits,
       (SELECT count(*) FROM billing.invoices WHERE invoice_id::text LIKE 'de1e0000-%') AS invoices;

COMMIT;
