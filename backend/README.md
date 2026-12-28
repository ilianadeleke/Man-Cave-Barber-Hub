# Backend: Spring Boot microservices

Spring Boot 3 (Java 21) microservices behind a **Spring Cloud Gateway**. Supabase is used only as the
PostgreSQL database: all services share one database, and **each service owns its own schema**.
Login is handled by **Auth0**; the gateway validates the token once for every service.

This is the **sprint 1 shell**: everything builds and starts, but no features exist yet.

```
Angular (4200) ──/api──▶ api-gateway (8080) ──▶ customers-service     7001   schema: customers
                         Auth0 JWT check       ├▶ barbers-service      7002   schema: barbers
                         CORS                  ├▶ catalog-service      7003   schema: catalog
                         role rules            ├▶ appointments-service 7004   schema: appointments
                                               ├▶ billing-service      7005   schema: billing
                                               ├▶ loyalty-service      7006   schema: loyalty
                                               └▶ analytics-service    7007   schema: analytics
                                                          │
                                                          ▼
                                        PostgreSQL (local Docker or Supabase)
```

| Service | Gateway path(s) | Sub-domain / use cases |
|---|---|---|
| customers-service | `/api/v1/customers/**` | Customer profiles |
| barbers-service | `/api/v1/barbers/**` | Barber management (UC-10) |
| catalog-service | `/api/v1/services/**` | Service catalog and pricing (UC-08, UC-11) |
| appointments-service | `/api/v1/appointments/**` | Scheduling, holds, availability, walk-ins, shop hours (UC-01, 05, 06, 12, 13) |
| billing-service | `/api/v1/invoices/**` | Invoices, receipts, GST/QST, revenue split (UC-03) |
| loyalty-service | `/api/v1/rewards/**`, `/api/v1/reviews/**` | Loyalty rewards and reviews (UC-02, 04, 09) |
| analytics-service | `/api/v1/analytics_summary/**` | Read-only KPIs (UC-07) |

## Run it locally

Everything in Docker, from the repository root:

```
docker compose up --build
```

Or start Postgres in Docker and run the services you're working on from IntelliJ
(open the `backend` folder; Gradle imports all 8 projects):

```
docker compose up postgres
cd backend
./gradlew :api-gateway:bootRun
./gradlew :barbers-service:bootRun      # one terminal per service you need
```

Tests for every project: `./gradlew test` (in-memory H2, no Docker needed). One project: `./gradlew :barbers-service:test`.

## Adding a feature to a service

The gateway forwards requests **with the same path**, so controllers use the full path:
`@RequestMapping("/api/v1/barbers")` in barbers-service. Inside a service, follow the petclinic layers:

```
com.mancave.barberhub.<service>
├── presentationlayer   controllers + request/response DTOs
├── businesslayer       service interfaces + implementations (business rules)
├── dataaccesslayer     JPA entities + repositories
└── utils/exceptions    exceptions + GlobalControllerExceptionHandler (same error format in every service)
```

Errors: throw `NotFoundException`, `InvalidInputException` or `ConflictException` with a message key from
`messages.properties` / `messages_fr.properties`, and let the handler build the response. See [`docs/cross-cutting/error-handling.md`](../docs/cross-cutting/error-handling.md).

A service only reads and writes **its own schema**. If it needs data owned by another service, call
that service's API (by ID), never its tables.

A **new path** (e.g. `/api/v1/shop-hours`) needs a route in `api-gateway/src/main/resources/application.yml`
and its role rule in `api-gateway/.../config/SecurityConfig.java`.

## Database changes (Flyway)

Each service has its own `src/main/resources/db/migration` folder. Add `V<next number>__<description>.sql`
there (e.g. `V1__create_barbers_table.sql`). Tables are created in the service's schema automatically.
Never edit a migration that has already been merged. Hibernate is set to `validate`, so an entity that
doesn't match its table fails at startup.

## Using Supabase

Copy `.env.example` (repo root) to `.env` and fill in the Supabase JDBC URL, user and password
(Supabase: Project Settings > Database). Every service uses the same three variables. In IntelliJ,
set `DB_URL`, `DB_USER`, `DB_PASSWORD` on each Spring Boot run configuration.

Each service keeps a small connection pool (3) so all 7 fit under Supabase's connection limit.

## Auth0

`SECURITY_ENABLED=false` (the default) lets every request through the gateway. Once the Auth0 tenant
and API exist, set `SECURITY_ENABLED=true`, `AUTH0_ISSUER_URI` and `AUTH0_AUDIENCE` on the api-gateway,
and add the role rule for each endpoint in `config/SecurityConfig.java`. Roles are read from the
`https://mancave-barberhub/roles` claim, which an Auth0 Action must add to the access token.
Only the gateway is exposed publicly in deployment, so the services don't validate tokens themselves.

### Who is calling? (identity headers)

After validating the token, the gateway's `UserHeadersFilter` removes any `X-User-*` header sent by the
browser and adds these from the token:

| Header | Value |
|---|---|
| `X-User-Sub` | Auth0 user id (`sub`), e.g. `auth0|abc…` or `google-oauth2|123…` |
| `X-User-Email` | login email (`https://mancave-barberhub/email` claim) |
| `X-User-Email-Verified` | `true` / `false` (`https://mancave-barberhub/email_verified` claim) |
| `X-User-Roles` | comma-separated roles, e.g. `CUSTOMER` |

In customers-service, add an `AuthenticatedUser` parameter to a controller method to receive them
(see `utils/security`). Other services can copy that package.

With `SECURITY_ENABLED=false`, the gateway forwards these headers as sent, so you can test locally without Auth0:

```
curl -X POST http://localhost:8080/api/v1/customers/me \
  -H "Content-Type: application/json" \
  -H "X-User-Sub: auth0|local-test" -H "X-User-Email: alex@mail.com" \
  -H "X-User-Email-Verified: false" -H "X-User-Roles: CUSTOMER" \
  -d '{"firstName":"Alex","lastName":"Tremblay","phoneNumber":"514-604-2040","preferredLanguage":"FR"}'
```

The `CUSTOMER` role and the email claims are added to the access token by the Auth0 Post-Login Action
(MCBH-15).

### Access rules (MCBH-27)

The gateway refuses every path that has no role rule in `config/SecurityConfig.java` (401 without a token,
403 with one), so a new endpoint needs its rule before it can be called. Public on purpose:
`POST /api/v1/customers/signup`, `GET /api/v1/services`, `GET /api/v1/services/{id}`, `GET /api/v1/barbers/active`,
`GET /api/v1/shop-hours`, plus `GET /api/v1/invoices/tax-rates`,
`GET /api/v1/invoices/shop-info`, `POST /api/v1/client-errors` and `/actuator/health`.
None of them return personal contact or commission data. `shop-info` returns only the shop's own name, address and phone.

customers-service and barbers-service check the role again and always take the user from the token, never from
an ID in the URL or the body: a customer only reaches their own data through `/me`, a barber only their own
availability, and the admin reaches everyone's.

### Error reporting (MCBH-21)

| Endpoint | Who | What it does |
|---|---|---|
| `POST /api/v1/client-errors` | anyone | the frontend reports an unexpected browser error; the gateway logs it with the time, request ID and the user (when logged in) and returns 202 (see [`docs/cross-cutting/error-handling.md`](../docs/cross-cutting/error-handling.md)) |

### Customer accounts (MCBH-15)

| Endpoint | Who | What it does |
|---|---|---|
| `POST /api/v1/customers/signup` | anyone | "Create your account" form: creates the Auth0 user (Auth0 sends the verification email), the customer profile and a `CUSTOMER` account |
| `GET /api/v1/customers/me` | `CUSTOMER` | the logged-in customer's profile (404 if a Google user hasn't completed it yet) |
| `POST /api/v1/customers/me` | `CUSTOMER` | completes the profile of someone who signed up with Google |
| `POST /api/v1/customers/me/verification-email` | `CUSTOMER` | resends the verification email |
| `GET /api/v1/customers` | `ADMIN` | every customer profile, sorted by last name (MCBH-27) |
| `GET /api/v1/customers/{customerId}` | `ADMIN` | one customer profile; customers use `/me` instead (MCBH-27) |
| `POST /api/v1/appointments` | `CUSTOMER` with a verified email | books an appointment (blocked at the gateway until the email is verified; see [Booking](#booking-an-appointment-mcbh-25--cust-04a)). The gateway also lets `POST /api/v1/appointments/holds` through, but nothing serves it yet |
| `GET /api/v1/appointments/{appointmentId}` | `CUSTOMER` | one of the customer's own appointments (the confirmation page) |

Signup and resend call the Auth0 Management API, so customers-service needs `AUTH0_DOMAIN`,
`AUTH0_MGMT_CLIENT_ID` and `AUTH0_MGMT_CLIENT_SECRET` (an M2M app with the `create:users`, `delete:users`
and `update:users` scopes, see `.env.example`). Without them, these endpoints return 503.

Error messages are in English and French: every service picks `messages.properties` or
`messages_fr.properties` from the `Accept-Language` header the frontend sends.

**Where the `CUSTOMER` role comes from.** The roles, `email` and `email_verified` claims are added by an
Auth0 Post-Login Action. Its code, how it picks the role and how to set it up are in
[`docs/operations/auth0/post-login-action.js`](../docs/operations/auth0/post-login-action.js). In short: a user with no Auth0
role gets `CUSTOMER`, and a user who already has a role keeps it, so barber accounts must get `BARBER`
in Auth0 before their first login. customers-service also saves `CUSTOMER` as the role of every account
it creates (`user_accounts.role`).


### Services and pricing (MCBH-19)

| Endpoint | Who | What it does |
|---|---|---|
| `GET /api/v1/services` | anyone | active services only (what customers can book) |
| `GET /api/v1/services/all` | `ADMIN` | every service, hidden ones included |
| `POST /api/v1/services` | `ADMIN` | adds a service: name, description, category, duration (whole minutes > 0), price (> 0, 2 decimals), active |
| `PUT /api/v1/services/{serviceId}` | `ADMIN` | changes any of these fields, including active/hidden |
| `DELETE /api/v1/services/{serviceId}` | `ADMIN` | deactivates the service (hidden): the row stays in `catalog.services`, so past appointments keep it |

Categories: `HAIRCUT`, `BEARD`, `SHAVE`, `COLOUR`, `KIDS`, `PACKAGE`, `OTHER`.

The gateway checks the `ADMIN` role, like billing settings: catalog-service itself doesn't, so the page also works with `SECURITY_ENABLED=false`. Example:

```
curl -X POST http://localhost:8080/api/v1/services \
  -H "Content-Type: application/json" \
  -d '{"name":"Haircut","description":"Clipper or scissors, wash included","category":"HAIRCUT","durationMinutes":45,"price":35.00,"active":true}'
```

The admin page is `/admin/services` in the frontend (Services and Pricing in the admin side nav). The Auth0 user needs the `ADMIN` role (User Management > Roles).

### Barber photos (MCBH-71)

Admin-only multipart upload/replacement and deletion endpoints are described in
[Shop image storage](../docs/shop-image-storage.md), including Supabase setup and testing.
The existing barber photo URL field is retained; no database migration is required.

### Barber availability (MCBH-26)

| Endpoint | Who | What it does |
|---|---|---|
| `GET /api/v1/barbers/{barberId}/availability` | `CUSTOMER`, `ADMIN`, or the `BARBER` it belongs to | a barber's 7 weekly days and upcoming time off (another barber gets 403) || `GET`, `PUT /api/v1/barbers/me/availability` | `BARBER` | read or replace the logged-in barber's week (400 if outside the shop hours) |
| `PUT /api/v1/barbers/{barberId}/availability` | `ADMIN` | replace any barber's week |
| `POST /api/v1/barbers/me/time-off`, `DELETE /api/v1/barbers/me/time-off/{timeOffId}` | `BARBER` | add or remove the logged-in barber's time off |
| `POST /api/v1/barbers/{barberId}/time-off`, `DELETE /api/v1/barbers/{barberId}/time-off/{timeOffId}` | `ADMIN` | add or remove any barber's time off |
| `POST /api/v1/barbers/me/availability/check`, `POST /api/v1/barbers/me/time-off/check` | `BARBER` | how many booked appointments a change would remove (always 0 until CUST-04) |

"Me" is the barber linked to the JWT subject in the customers-service `UserAccount` record. The internal account lookup uses the existing SHOP-02 shared key; changing contact email does not change this link. Only active barber profiles can use self-service. For seeded or manually created Auth0 barbers, see [legacy account linking](../docs/operations/legacy-barber-account-linking.md). The shop hours come
from appointments-service (`APPOINTMENTS_SERVICE_URL`). The booked-appointment check is `AppointmentConflictChecker`;
replace `NoAppointmentConflictChecker` when CUST-04 lands.

### Confirmation invoice (MCBH-38)

| Endpoint | Who | What it does |
|---|---|---|
| `GET /api/v1/invoices/appointments/{appointmentId}` | `CUSTOMER` | the invoice number, the address it was emailed to and the email status (`PENDING`, `SENT` or `FAILED`); 404 for anyone else's |
| `GET /api/v1/invoices?search=&date=` | `ADMIN` | the 50 newest invoices that match a customer name or invoice number and an appointment date (`yyyy-mm-dd`); both filters are optional |
| `POST /api/v1/invoices/{invoiceId}/resend` | `ADMIN` | emails the invoice again to `{email}`. 200 with the updated invoice, 409 while the first email is still being sent, 502 if the email couldn't be sent |
| `POST /internal/invoices` | appointments-service only (shared key, not routed by the gateway) | creates the invoice of a booked appointment and emails it |

Setup and rules: [`docs/features/confirmation-invoice.md`](../docs/features/confirmation-invoice.md).

### Booking an appointment (MCBH-25 / CUST-04a)

| Endpoint | Who | What it does |
|---|---|---|
| `GET /api/v1/appointments/slots?serviceId=&barberId=&date=` | `CUSTOMER` | free slots on one date (`yyyy-mm-dd`); without `barberId` ("No preference"), every barber who offers the service. The answer includes the service's `price` |
| `GET /api/v1/appointments/slots/week?serviceId=&from=` | `CUSTOMER` | seven days from `from`: for each day, every barber's working hours (clipped to the shop's hours) and the free slots. The booking page uses this one |
| `POST /api/v1/appointments` | `CUSTOMER` with a verified email | saves the appointment: `{serviceId, barberId, date, startTime}`. 201 with the saved appointment, 422 if the time isn't one the slot list offers |
| `GET /api/v1/appointments/{appointmentId}` | `CUSTOMER` | the customer's own appointment; 404 for anyone else's |

appointments-service builds the slots from:

- the service's duration (catalog-service, `CATALOG_SERVICE_URL`);
- the barbers who offer it and their weekly hours, breaks and time off (barbers-service, `BARBERS_SERVICE_URL`). The customer's token is passed on, because barbers-service checks it;
- the shop's opening hours and closed dates (its own `shop_hours` tables).

Slots start every 30 minutes and last as long as the service. Slots that have already started and past dates
return nothing. Booked times come from `BookedSlotsProvider`; `NoBookedSlotsProvider` returns none until
CUST-04b (MCBH-73), so a booked time still shows as free.
If barbers-service or catalog-service can't answer, the endpoints return 503.

The customer comes from the token (`sub`), or from the gateway's `X-User-Sub` header when appointments-service
runs without security; never from the body. The appointment keeps a copy of the service name, price and duration
and of the barber's name, so later catalog changes don't change it. See
[`docs/features/booking.md`](../docs/features/booking.md).
