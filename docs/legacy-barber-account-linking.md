# Link an existing barber account (operator procedure)

SHOP-02 creates the Auth0 account and its local profile link together. Older or seeded
barber profiles may have been created separately from Auth0. After SHOP-06, matching
an editable contact email is not sufficient proof of schedule ownership. A legacy
account must have an explicit link to its employee ID in each database where it is used.

This is a one-time, privileged reconciliation procedure, not a public API or automatic
email fallback. It uses the existing `customers.user_accounts` mapping. Only an
operator authorized to manage the target environment and verify staff identities should
run it. The script does not contact Auth0; the operator must verify the mapping there.

1. In the correct Auth0 tenant, verify the existing user's exact `user_id`, login email,
   BARBER role and ownership of the intended employee profile. If Google and database
   identities share an email, choose the verified identity intended for staff login.
2. Back up the target database using the team's normal procedure. Confirm the correct
   Compose project/environment; preview and local databases have separate data.
3. Inspect existing profiles and links (PowerShell, project root; local example):

   ```powershell
   docker compose -p shop02-demo exec -T postgres psql -U barberhub -d barberhub -c "SELECT barber_id, first_name, last_name, email, barber_status FROM barbers.barbers;"
   docker compose -p shop02-demo exec -T postgres psql -U barberhub -d barberhub -c "SELECT auth0_user_id, email, role, linked_profile_id, is_active FROM customers.user_accounts;"
   ```

4. For an active, unlinked employee, substitute the verified values below. The login
   email is the Auth0 account email, not necessarily the current contact email.
   Do not use this to reassign an existing link or activate an inactive employee.

   ```powershell
   Get-Content -Raw backend/scripts/link-existing-barber.sql | docker compose -p shop02-demo exec -T postgres psql -U barberhub -d barberhub -v 'auth0_id=REPLACE_WITH_EXACT_AUTH0_USER_ID' -v 'login_email=REPLACE_WITH_LOGIN_EMAIL' -v 'barber_id=REPLACE_WITH_EXISTING_BARBER_UUID'
   ```

   For a PR preview, an authorized deployment operator runs the same SQL against the
   correct preview database with its Compose project and configured database credentials.
   Never put real user IDs, passwords or mappings in the repository or a public comment.

5. Log in with the linked Auth0 identity and open My Availability. Verify 200, then edit
   the employee contact email and verify the same login still resolves the same barber ID.
   Deactivate a disposable linked profile and verify self-service now returns 404 while
   the admin can still view its history. Check that unrelated barber identities remain denied.

The script inserts only a new BARBER account link, refuses conflicting subject/email/profile
mappings or an inactive/missing profile, and is idempotent for an identical active mapping.
It leaves Auth0, employee records and existing account links unchanged. Conflicting legacy
accounts require individual reconciliation by the authorized operator, not an overwrite.
