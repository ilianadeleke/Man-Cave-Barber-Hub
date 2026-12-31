<div align="center">

#  Man Cave Barber Hub (MCBH)

**Production:** https://app.mcbh-previews.duckdns.org

**Live demo (latest main):** https://demo.mcbh-previews.duckdns.org (log in with a test account)

**Book a haircut, run the shop, reward loyal clients: one web app for customers, barbers and the shop owner.**

![Angular](https://img.shields.io/badge/Angular-DD0031?logo=angular&logoColor=white)
![TypeScript](https://img.shields.io/badge/TypeScript-3178C6?logo=typescript&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-6DB33F?logo=springboot&logoColor=white)
![Java](https://img.shields.io/badge/Java_21-ED8B00?logo=openjdk&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?logo=docker&logoColor=white)
![Supabase](https://img.shields.io/badge/Supabase-3FCF8E?logo=supabase&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?logo=postgresql&logoColor=white)
![Auth0](https://img.shields.io/badge/Auth0-EB5424?logo=auth0&logoColor=white)

</div>

---

##  About This Project

Man Cave Barber Hub is a web application for an independent barbershop. It replaces phone bookings,
paper schedules and punch cards with one bilingual (English/French) platform where:

- **Customers** book appointments online, get invoices by e-mail, earn loyalty points and leave reviews.
- **Barbers** manage their availability, see their daily schedule, register walk-ins and track their earnings.
- **The administrator** (shop owner) manages services and prices, employees and commission splits,
  the reward program, and follows the shop's performance on an analytics dashboard.


##  Features

| Area | What it does | Actor |
|---|---|---|
| Appointment booking | Browse services and barbers, see free time slots, book and get a confirmation, view or cancel upcoming appointments | Customer |
| Barber schedule | Daily / weekly / monthly schedule, working hours and time off, walk-in registration | Barber |
| Billing | Automatic invoice after each visit with **GST + QST**, invoice history, resend and void, barber/shop **revenue split** | Customer, Barber, Admin |
| Loyalty & rewards | Points earned per visit or per dollar, point balance, reward redemption applied as a discount on the receipt | Customer, Admin |
| Reviews | Rate a completed visit (1 to 5) with a comment; admin moderation before publishing | Customer, Admin |
| Shop management | Services and pricing, service categories, employees and commission rates, shop opening hours, customer accounts | Admin |
| Analytics | Appointments, revenue and most popular services (barbers see only their own numbers) | Barber, Admin |
| Cross-cutting | Auth0 login (e-mail or Google), role-based access, session timeout, EN/FR switch, keyboard and screen-reader accessibility, form validation, audit log, daily backups | Everyone |

### Use cases

| ID | Use case | Actor |
|---|---|---|
| UC-01 | Book Appointment | Customer |
| UC-02 | Create Review | Customer |
| UC-03 | Receive Invoice | Customer |
| UC-04 | Collect Rewards | Customer |
| UC-05 | Register Walk-in Customer | Barber |
| UC-06 | Update Availabilities | Barber |
| UC-07 | View Analytics Dashboard | Barber, Admin |
| UC-08 | Adjust Service Pricing | Admin |
| UC-09 | Configure Reward System | Admin |
| UC-10 | Manage Employees | Admin |
| UC-11 | View Available Services and Barbers | Customer |
| UC-12 | Check Availability | Customer |
| UC-13 | View Daily Schedule | Barber |

## Architecture

MCBH is a microservice application (see the C4 diagrams in [`docs/architecture/c4`](docs/architecture/c4)).
The Angular frontend talks to a single **API gateway**, which checks the Auth0 token and forwards each
request to the Spring Boot microservice that owns it. Supabase is used only as the PostgreSQL database:
all services share one database, and each service owns its own schema.

```
 Customer / Barber / Admin
            │  HTTPS
            ▼
 ┌──────────────────────────┐      ┌─────────────┐
 │ Single-Page Application  │─────▶│   Auth0     │  login, JWT with role
 │ Angular, TypeScript      │      └─────────────┘
 └────────────┬─────────────┘
              │  JSON / HTTPS (JWT)
              ▼
 ┌──────────────────────────┐
 │ API Gateway              │  Spring Cloud Gateway: JWT check, roles, CORS, routing
 └────────────┬─────────────┘
              ▼
 ┌──────────────────────────────────────────────────────────────┐      ┌─────────────────────┐
 │ Spring Boot microservices                                    │─────▶│ Notification system │
 │ customers · barbers · catalog · appointments · billing ·     │      └─────────────────────┘
 │ loyalty · analytics                                          │
 └────────────┬─────────────────────────────────────────────────┘
              ▼
 ┌──────────────────────────┐
 │ PostgreSQL (Supabase)    │  one schema per service
 └──────────────────────────┘
```

| Tier | Technology | Responsibility |
|---|---|---|
| Presentation | Angular, TypeScript | One dashboard per role (Customer, Barber, Admin), route guards, i18n |
| Gateway | Spring Cloud Gateway | Single entry point: Auth0 JWT validation, role rules, CORS, routing to services |
| Business | Spring Boot 3 microservices (Java 21) | Bookings and availability, invoices with GST/QST, revenue split, loyalty points, e-mails |
| Data | PostgreSQL (Supabase), Flyway migrations | Customers, barbers, services, schedules, appointments, receipts, loyalty, reviews |

| Service | Port | Gateway path(s) | Schema |
|---|---|---|---|
| api-gateway | 8080 | entry point for the frontend | |
| customers-service | 7001 | `/api/v1/customers/**` | customers |
| barbers-service | 7002 | `/api/v1/barbers/**` | barbers |
| catalog-service | 7003 | `/api/v1/services/**` | catalog |
| appointments-service | 7004 | `/api/v1/appointments/**` | appointments |
| billing-service | 7005 | `/api/v1/invoices/**` | billing |
| loyalty-service | 7006 | `/api/v1/rewards/**`, `/api/v1/reviews/**` | loyalty |
| analytics-service | 7007 | `/api/v1/analytics_summary/**` | analytics |

### Domain model (DDD)

One bounded context, **Barbershop Management**, split into sub-domains:
Customer, Barber, Service Catalog, Appointment Scheduling (incl. Shop Schedule), Billing (Receipt, revenue split),
Loyalty, Review and Analytics.

Key business rules:
- A barber cannot be double-booked, and a barber's schedule must fit inside the shop's opening hours.
- `total = subtotal − discount + tip + GST + QST`; `barberShare + shopShare = total`.
- A walk-in always creates (or finds) a customer profile by phone number.
- A review is only allowed on a completed appointment, with a rating from 1 to 5.

## Backups

The analytics-service backs up all service schemas daily at 03:00 (Toronto time). Admins can run one from the admin dashboard. Failures email `BACKUP_ALERT_EMAIL`. Backups are kept for 8 days, so there are always at least 7 full days of backups.

### Restore
```bash
docker compose cp analytics-service:/backups/<file>.dump ./restore.dump
docker compose cp ./restore.dump postgres:/tmp/restore.dump
docker compose exec postgres pg_restore -U barberhub -d barberhub --clean --if-exists --no-owner /tmp/restore.dump
```
To test without touching real data, run `createdb -U barberhub restore_test` in the postgres container first and restore into `restore_test` instead.

> Git Bash: run `export MSYS_NO_PATHCONV=1` first.

## Passwords and account protection (Auth0)

Passwords are stored and checked by Auth0, never by our services. These settings live on the Auth0 tenant, not in Git, so this section is their copy of record. Change it in the same PR as the tenant.

**Password policy: Fair**, set on the `Username-Password-Authentication` database connection (Authentication > Database > Username-Password-Authentication > Authentication Methods > Password):
- at least 8 characters
- at least one lower-case letter, one capital letter and one number

The signup form checks the same rule (`AppValidators.password`), so users see the message before Auth0 refuses the password. The backend has no copy of it: Auth0 refuses a weak password, and customers-service returns that as `error.customer.passwordRejected`.

| Setting | Value | Where in the Auth0 dashboard |
|---|---|---|
| Brute-force Protection | Blocks the account after **5** failed log-ins in a row from the same IP; Block on; notification email on | Security > Attack Protection > Brute-force Protection |
| Change Password (Link) email | EN/FR template; URL lifetime **3600 s (1 hour)** | Branding > Email Templates > Change Password (Link) |
| Blocked Account email | EN/FR template (no Redirect To: enterprise plans only) | Branding > Email Templates > Blocked Account Email |
| Email provider | Custom SMTP, team Gmail, until the shop has a domain | Branding > Email Provider |
- **Forgot password:** `/login` links to `/forgot-password`, which calls Auth0 `POST /dbconnections/change_password` from the browser. Auth0 answers the same way whether or not the account exists, so the page can't be used to find out who has an account.
- Choosing a new password also removes a brute-force block.
- The 1-hour lifetime also applies to the barber password-setup email. A barber whose link expired uses "Forgot password?".
- **Email language:** both templates pick English or French from `user_metadata.preferred_language`, which customers-service saves at signup. Accounts without it get English.
- The templates are in [`docs/operations/auth0/email-templates`](docs/operations/auth0/email-templates). Auth0 only uses custom templates with a custom email provider.

## Repository structure

```
man-cave-barber-hub/
├── frontend/              Angular SPA (customer, barber and admin dashboards)
├── backend/               Gradle multi-project (see backend/README.md)
│   ├── api-gateway/       Spring Cloud Gateway
│   └── *-service/         One Spring Boot microservice per sub-domain, each with its own Flyway migrations
├── docker-compose.yml     Local stack: Postgres, all services, gateway and frontend
├── .env.example           Supabase and Auth0 settings (copy to .env)
├── docs/                  Team documentation (see docs/documentation.md for the full index)
│   ├── documentation.md   How the docs are organized, and the index of every doc
│   ├── contributing/      Git and PR rules, and the principles every feature PR follows
│   ├── cross-cutting/     Rules that apply to every feature (error handling, validation…)
│   ├── features/          How one feature or API works
│   ├── architecture/      C4 diagrams and other design views
│   └── operations/        Procedures and copies of settings that live outside Git (Auth0)
└── .github/               Issue / PR templates and CI workflow
```

## Getting started

### Prerequisites

- [Java 21 JDK](https://adoptium.net/) (Gradle is included through the wrapper)
- [Node.js](https://nodejs.org/) 22.22+ or 24 LTS, and npm
- [Docker Desktop](https://www.docker.com/products/docker-desktop/) (must be running before `docker compose`)
- [IntelliJ IDEA](https://www.jetbrains.com/idea/)
- Supabase and Auth0 credentials for the shared environment (ask a team member)

### 1. Clone

```bash
git clone https://github.com/ilianadeleke/Man-Cave-Barber-Hub.git
cd Man-Cave-Barber-Hub
```

### 2. Run everything with Docker

```bash
docker compose up --build
```

| URL | What |
|---|---|
| http://localhost:4200 | Frontend |
| http://localhost:8080 | API gateway (all API calls go through `/api/v1/...`) |
| http://localhost:8080/actuator/gateway/routes | Routes from the gateway to each service |
| localhost:5432 | Local PostgreSQL (database, user and password: `barberhub`) |

By default the services use the local Postgres container and Auth0 checks are off.
To use the shared Supabase database or turn on Auth0, copy `.env.example` to `.env` and fill it in.

### 3. Or run parts from IntelliJ

```bash
docker compose up postgres                 # database only
cd backend
./gradlew :api-gateway:bootRun             # gateway on :8080
./gradlew :barbers-service:bootRun         # any service you're working on
cd ../frontend
npm install
npm start                                  # http://localhost:4200, /api is proxied to :8080
```

> Never commit real keys. `.env` is git-ignored.

### Useful commands

| Command | Where | What |
|---|---|---|
| `npm start` | `frontend/` | Dev server with live reload |
| `npm test` | `frontend/` | Frontend unit tests |
| `npm run build` | `frontend/` | Production build |
| `./gradlew test` | `backend/` | Tests for the gateway and every service |
| `./gradlew :<service>:bootRun` | `backend/` | Run one service |
| `docker compose up --build` | root | Run the whole stack |
| `docker compose down` | root | Stop the stack (`-v` also deletes the local database) |

To add a feature, a database migration or a new gateway route, see [`backend/README.md`](backend/README.md).

### PR previews

Every pull request gets its own running copy of the app, with demo data, at
`https://pr-<PR number>.mcbh-previews.duckdns.org`. The link is posted as a comment on the PR a few
minutes after each push (the first build takes longer), and the preview is deleted when the PR is closed.

- It runs on the team's Oracle Cloud VM through a self-hosted GitHub runner
  (`.github/workflows/preview.yml`, `docker-compose.preview.yml`).
- Each preview has its own empty database plus the seed data. Nothing is shared with dev or other PRs.
- Log in with a test account. Previews use the dev Auth0 tenant.
- To turn previews off: **Actions > PR preview > ... > Disable workflow**.

Maintenance on the VM (`ssh ubuntu@<vm-ip>`):

| Task | Command |
| --- | --- |
| See running previews | `docker ps --filter name=pr-` |
| Logs of one service | `docker compose -p pr-12 logs -f api-gateway` |
| Remove a preview by hand | `docker compose -p pr-12 down -v --rmi local` and delete `/opt/previews/caddy/sites/pr-12.caddy` |
| Disk usage / clean old layers | `docker system df`, then `docker builder prune -f` |
| Runner status | `cd ~/actions-runner && sudo ./svc.sh status` |

### Production

**URL:** https://app.mcbh-previews.duckdns.org

Production runs on the team's Oracle Cloud VM, next to the demo (`.github/workflows/production.yml`,
`docker-compose.prod.yml`). It uses Supabase instead of a local Postgres, and has no demo data. Only the
frontend is public: the API gateway has no public port, and its CORS setting accepts only the production URL.

#### How to deploy

| Task | How |
| --- | --- |
| Deploy | Merge a PR into `main`. **Actions > Production** builds it, starts it and checks the live site |
| Deploy again without a new merge | **Actions > Production > Run workflow**, on `main` |
| Undo a bad release | Open the merged PR, click **Revert**, and merge the new PR. Database migrations are not undone |
| See the logs (on the VM) | `docker logs --tail 100 production-api-gateway-1` (or another service's name) |

A red run says what failed: a missing setting (`AUTH0_DOMAIN is missing`), the logs of a service that didn't
start, or the check of the live site that didn't pass.

#### Settings and secrets

Set up by the repo owner (MCBH-88). Only the owner can change these settings; ask them if something is missing.

- **Database and photo storage:** the Supabase project `Man-Cave-Barber-Hub` (ca-central-1). Flyway creates the
  schemas on the first start. `DB_URL` is the **session pooler** address (port 5432), starting with `jdbc:postgresql://`.
- **Secrets:** stored in the GitHub environment `production` (Settings > Environments), which only `main` can use.
  The values are never committed; the owner shares them privately. Every name below must exist **in the
  environment**: if one is missing there, GitHub uses the repository secret of the same name, which is the dev value.

| Kind | Names |
| --- | --- |
| Secrets | `DB_URL`, `DB_USER`, `DB_PASSWORD`, `SUPABASE_URL`, `SUPABASE_STORAGE_SECRET_KEY`, `AUTH0_ISSUER_URI`, `AUTH0_DOMAIN`, `AUTH0_AUDIENCE`, `AUTH0_MGMT_CLIENT_ID`, `AUTH0_MGMT_CLIENT_SECRET`, `AUTH0_BARBER_ROLE_ID`, `AUTH0_SPA_CLIENT_ID`, `SHOP02_INTERNAL_KEY` |
| Variables | `PROD_HOST` (`app.mcbh-previews.duckdns.org`, without `https://`), `SUPABASE_STORAGE_BUCKET` |
| For invoice emails | Secret `RESEND_API_KEY`, variable `RESEND_FROM_EMAIL`. The deploy works without them, but no invoice is sent |

#### Auth0 tenant for production

The frontend, the gateway and customers-service all take their tenant from the secrets above. On that tenant:

| Where in the Auth0 dashboard | Value |
| --- | --- |
| Applications > the single-page app > Allowed Callback URLs, Allowed Web Origins | `https://app.mcbh-previews.duckdns.org` |
| Same app > Allowed Logout URLs | `https://app.mcbh-previews.duckdns.org, https://app.mcbh-previews.duckdns.org/login` |
| Same app > Refresh Token Rotation | On |
| Applications > APIs > the API whose identifier is `AUTH0_AUDIENCE` | Allow Offline Access on |
| Applications > the machine-to-machine app > APIs > Management API | `create:users`, `delete:users`, `update:users`, `read:roles`, `create:role_members` |
| User Management > Roles | `CUSTOMER`, `BARBER`, `ADMIN` |
| Actions > Triggers > post-login | [`post-login-action.js`](docs/operations/auth0/post-login-action.js), with its 4 secrets |
| Password policy, attack protection, email templates | See [Passwords and account protection](#passwords-and-account-protection-auth0) |

#### After the first deploy

The database starts with the default shop hours, shop information and points rule, but no services or barbers,
so nothing can be booked yet:

1. In Auth0, create the owner's user and give it the `ADMIN` role **before** its first login.
2. Log in as the owner. Check **Settings** (hours and billing), add the services, then the barbers with the
   services they offer.
3. Set each barber's weekly hours: the barber does it in **My availability**.
4. Sign up as a customer, verify the email and book an appointment.

#### Repository protection

- **Protection of `main`:** a pull request with 2 approvals and passing `Backend (Gradle tests + JaCoCo)`,
  `Frontend (build + tests)` and `Frontend lint (ESLint + Prettier)` checks.
- **Security:** Dependabot alerts and security updates, secret scanning and push protection are on.
  Dependabot PRs don't get a preview.


## Roadmap

| Sprint | Dates | Focus |
|---|---|---|
| Sprint 1 | Nov 27 – Dec 10, 2026 | Setup, CI, auth, roles, i18n, services and employees |
| Sprint 2 | Dec 11 – Dec 17, 2026 | Browse services/barbers, free slots, availability, validation |
| Sprint 3 (MVP) | Jan 13 – Jan 19, 2027 | Booking confirmation, barber schedule, accessibility |
| Sprint 4 | Jan 20 – Feb 2, 2027 | Billing, walk-ins, appointment management, audit log |
| Sprint 5 | Feb 3 – Feb 16, 2027 | Loyalty & rewards, reviews, analytics |

Work is tracked in Jira, project key **MCBH**.

## Contributing

We use feature branches, pull requests and one required review. Before your first commit, read:

- [Git and pull request guidelines](docs/contributing/pull-requests.md): branches, commits, reviews and CI checks.
- [Feature principles](docs/contributing/feature-principles.md): what every code PR must respect (validation, error handling, translations, accessibility, access rules…).
- [Documentation guide](docs/documentation.md): where to put a new doc, and the index of every doc.

## Team

| Name | GitHub | Role |
|---|---|---|
| Ilian Adeleke | [@ilianadeleke](https://github.com/ilianadeleke) | Scrum Master Dev |
| Caue Argueiro Leite | [@cauealDEV](https://github.com/cauealDEV) | Product Owner Dev |
| Jacky Bolap | [@JackyKBK](https://github.com/JackyKBK) | Developer |
| Lazaro E. Sagarra Valdes| [@LazaroESV](https://github.com/LazaroESV) | Developer |
| William Marcotte | [@williammarcotte](https://github.com/williammarcotte) | Developer |

