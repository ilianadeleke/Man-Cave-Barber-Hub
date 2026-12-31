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
the demo is booked again, and the hours a barber changed come back. It never adds a second copy. Real rows
(other accounts, real bookings) are never touched.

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