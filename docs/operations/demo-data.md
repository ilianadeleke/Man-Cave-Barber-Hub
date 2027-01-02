# Demo data and test accounts (DEV-05)

One script loads the same demo data every time, so the Sprint Review scenario runs the same way: services
with prices, barbers with weekly hours, and a customer with past, upcoming and cancelled visits (with
their invoices). Three test accounts log in as the customer, a barber and the admin.

## What you get

| Data | Details |
| --- | --- |
| 6 services | Haircut $35 (Popular), Haircut and Beard $50, Beard cut $30, Scissors cut $50, Kids cut $22.50, Hot towel shave $40 (New) |
| 3 barbers | **Marco Rossi** Mon–Fri 9–17 with lunch 12–13 · **Karim Haddad** Tue–Fri 11–19, Sat 9–17 · **Sam Tremblay** Mon, Wed, Fri, Sat 9–17 |
| Customer | **Alex Martin**, English, linked to the customer test account |
| 8 visits | 4 past (21, 14, 7 and 3 days ago), 1 cancelled, 3 upcoming (in about 3, 8 and 15 days). A day the barber doesn't work moves to their next working day. |
| 7 invoices | One per booked visit (`INV-DEMO-1` …), marked as sent |
| Barber login | The barber test account logs in as **Marco**, and Marco's contact email is that account's email |

Dates are counted from today, so there are always past and upcoming visits, and the first upcoming visit
can still be cancelled (it's more than 24 hours away).

**Re-running resets it.** Every demo row has a fixed ID (they start with `de5e…`, `deba…`, `dec0…`, `dea0…`,
`de1e…`). Running the script again puts those rows back to their starting values: a visit cancelled during
the demo is booked again, and the hours a barber changed come back. It never adds a second copy. Visits the demo customer booked
during a rehearsal are deleted with their invoices. Real rows (other accounts, real bookings) are never
touched. To take everything out again, see [step 5](#5-remove-the-demo-data).

## 1. Create the test accounts in Auth0 (once per tenant)

Do this in the Auth0 dashboard of the environment you demo on. Use addresses from an inbox the team can read,
so verification, invoice and cancellation emails arrive. Gmail's `+` works well:
`yourteam+customer@gmail.com`, `yourteam+barber@gmail.com`, `yourteam+admin@gmail.com`.

1. **User Management > Users > + Create User**, connection **Username-Password-Authentication**. Create the
   three users with a strong password each.
2. **Barber:** open the user > **Roles** > **Assign Roles** > `BARBER`. Do it **before the first login**: the
   Post-Login Action gives `CUSTOMER` to anyone without a role.
3. **Admin:** same, with `ADMIN`. The admin needs nothing in the database.
4. **Customer:** no role to assign (the Action gives `CUSTOMER` at the first login). Open the user > **⋯** >
   **Send verification email**, and click the link in the inbox. Booking needs a verified email.
5. Copy each user's **user_id** (top of the user page, for example `auth0|6772f0c1a2b3c4d5e6f70812`).

**Passwords never go in the repository**, not even in a comment or a PR. Put the three logins in the team's
private channel (or a shared password manager).

## 2. Fill in `demo-accounts.env` (once per computer)

```powershell
Copy-Item backend\scripts\demo-accounts.env.example backend\scripts\demo-accounts.env
```

Fill in the two Auth0 IDs and emails (customer and barber). For Supabase, also paste the connection string
in `DATABASE_URL` (Supabase > Project Settings > Database > URI). The file is git-ignored.

## 3. Load or reset the demo data

The services must have started once on that database, so the tables exist (Flyway creates them).

```powershell
# Local Docker database
docker compose up -d postgres
.\backend\scripts\demo-seed.ps1

# Supabase (or any database in DATABASE_URL). Needs Docker for psql, nothing to install.
.\backend\scripts\demo-seed.ps1 -Target remote
```

It prints the 8 visits at the end, then "Demo data is ready."

**On Mac or Linux** (no PowerShell), run the SQL with psql directly. Use psql 17 or newer for Supabase:

```bash
psql "$DATABASE_URL" -v customer_auth0_id='auth0|…' -v customer_email='…' \
     -v barber_auth0_id='auth0|…' -v barber_email='…' -f backend/scripts/demo-seed.sql
```

For the local Docker database, pipe it in instead:
`docker compose exec -T postgres psql -U barberhub -d barberhub -v customer_auth0_id='auth0|…' … < backend/scripts/demo-seed.sql`

### If it stops with an error

| Message | What to do |
| --- | --- |
| `A demo email is already linked to another Auth0 user` | That email signed up through the app before. Use that user's Auth0 ID (see `SELECT auth0_user_id, email FROM customers.user_accounts;`), or another email. |
| `relation "catalog.services" does not exist` | The services never started on this database. Start them once, then run the script again. |
| `Missing -v customer_auth0_id=…` | A value is empty in `demo-accounts.env`. |

Everything runs in one transaction: when it fails, nothing is changed.

## 4. The demo scenario (check it before the review)

Run it after each reset. It's the manual end-to-end check that the data and the accounts work together.

1. **Visitor:** the home page and `/services` list the 6 services with their prices; `/barbers` shows Marco, Karim and Sam.
2. **Customer:** log in. My account shows 3 upcoming and 5 past visits (one marked cancelled). Cancel the
   first upcoming visit: it moves to the history, and the customer and Marco (the barber inbox) get an email.
3. **Customer:** book a Haircut with Karim on a Tuesday afternoon. The free times follow his hours (11:00 to 19:00).
4. **Barber (Marco):** log in. My availability shows Monday to Friday 9 to 17 with lunch.
5. **Admin:** log in. Settings, Services, Employees and Rewards open; the invoice search finds `INV-DEMO-3`.
6. Run the script again: the visit cancelled in step 2 is booked again, the Karim booking from step 3 (and its
   invoice) is gone, and nothing is duplicated.

## 5. Remove the demo data

On a shared database the demo services and barbers are visible and bookable on the site, so take them out
after the review:

```powershell
.\backend\scripts\demo-seed.ps1 -Remove                  # local Docker database
.\backend\scripts\demo-seed.ps1 -Remove -Target remote   # the database in DATABASE_URL
```

On Mac or Linux: `psql "$DATABASE_URL" -f backend/scripts/demo-remove.sql`.

It deletes every demo row (services, barbers and their hours, the customer, the two login links) and every
visit and invoice attached to them, including visits anyone booked with a demo barber or service. It prints
zeros for what is left, then "Demo data removed." It needs no Auth0 values and is safe to run twice. The Auth0
test users stay: delete them in the Auth0 dashboard if you no longer need them.
