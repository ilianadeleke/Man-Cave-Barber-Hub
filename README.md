<div align="center">

# 💈 Man Cave Barber Hub (MCBH)

**Book a haircut, run the shop, reward loyal clients: one web app for customers, barbers and the shop owner.**

![Angular](https://img.shields.io/badge/Angular-DD0031?logo=angular&logoColor=white)
![TypeScript](https://img.shields.io/badge/TypeScript-3178C6?logo=typescript&logoColor=white)
![Supabase](https://img.shields.io/badge/Supabase-3FCF8E?logo=supabase&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?logo=postgresql&logoColor=white)
![Auth0](https://img.shields.io/badge/Auth0-EB5424?logo=auth0&logoColor=white)
![CI](https://github.com/OWNER/man-cave-barber-hub/actions/workflows/ci.yml/badge.svg)

</div>

---

## 📖 About

Man Cave Barber Hub is a web application for an independent barbershop. It replaces phone bookings,
paper schedules and punch cards with one bilingual (English/French) platform where:

- **Customers** book appointments online, get invoices by e-mail, earn loyalty points and leave reviews.
- **Barbers** manage their availability, see their daily schedule, register walk-ins and track their earnings.
- **The administrator** (shop owner) manages services and prices, employees and commission splits,
  the reward program, and follows the shop's performance on an analytics dashboard.


## ✨ Features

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

## 🏗️ Architecture

MCBH is a three-tier application (see the C4 diagrams in [`docs/c4`](docs/c4)).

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
 ┌──────────────────────────┐      ┌─────────────────────┐
 │ API (Supabase)           │─────▶│ Notification system │  booking + invoice e-mails
 │ REST API, Edge Functions │      └─────────────────────┘
 └────────────┬─────────────┘
              ▼
 ┌──────────────────────────┐
 │ Database: PostgreSQL     │  Row Level Security per role
 └──────────────────────────┘
```

| Tier | Technology | Responsibility |
|---|---|---|
| Presentation | Angular, TypeScript | One dashboard per role (Customer, Barber, Admin), route guards, i18n |
| Business | Supabase API + Edge Functions (TypeScript) | Bookings and availability, invoices with GST/QST, revenue split, loyalty points, e-mails |
| Data | PostgreSQL (Supabase) | Customers, barbers, services, schedules, appointments, receipts, loyalty, reviews |

### Domain model (DDD)

One bounded context, **Barbershop Management**, split into sub-domains:
Customer, Barber, Service Catalog, Appointment Scheduling (incl. Shop Schedule), Billing (Receipt, revenue split),
Loyalty, Review and Analytics. The full model is in [`docs/domain-model`](docs/domain-model).

Key business rules:
- A barber cannot be double-booked, and a barber's schedule must fit inside the shop's opening hours.
- `total = subtotal − discount + tip + GST + QST`; `barberShare + shopShare = total`.
- A walk-in always creates (or finds) a customer profile by phone number.
- A review is only allowed on a completed appointment, with a rating from 1 to 5.

## 📁 Repository structure

```
man-cave-barber-hub/
├── frontend/              Angular SPA (customer, barber and admin dashboards)
├── backend/
│   └── supabase/          Supabase project: config, Edge Functions, SQL migrations
├── database/              ERD, seed data and SQL helper scripts
├── docs/
│   ├── c4/                C4 Level 2, Level 3 and deployment diagrams (.puml + .png)
│   ├── domain-model/      DDD domain model (M1 original, M2 updated)
│   ├── use-cases/         Use case diagrams
│   ├── dlcd-dlsd/         Design-level class and sequence diagrams
│   ├── ui-mockups/        Figma mockups
│   └── milestones/        Milestone deliverables (proposal, M1, M2…)
└── .github/               Issue / PR templates and CI workflow
```

## 🚀 Getting started

### Prerequisites

- [Node.js](https://nodejs.org/) 20 LTS and npm
- [Angular CLI](https://angular.dev/tools/cli): `npm install -g @angular/cli`
- [Docker Desktop](https://www.docker.com/products/docker-desktop/) (runs Supabase locally)
- [Supabase CLI](https://supabase.com/docs/guides/cli)
- An Auth0 tenant (ask a team member for the dev credentials)

### 1. Clone

```bash
git clone https://github.com/OWNER/man-cave-barber-hub.git
cd man-cave-barber-hub
```

### 2. Start the backend and database (local Supabase)

```bash
cd backend
supabase start          # API on localhost:54321, Postgres on localhost:54322
supabase db reset       # applies migrations and seed data
```

### 3. Configure and run the frontend

```bash
cd frontend
cp src/environments/environment.example.ts src/environments/environment.ts
# fill in SUPABASE_URL, SUPABASE_ANON_KEY, AUTH0_DOMAIN, AUTH0_CLIENT_ID
npm install
ng serve                # http://localhost:4200
```

> Never commit real keys. `environment.ts` and `.env` files are git-ignored.

### Useful commands

| Command | Where | What |
|---|---|---|
| `ng serve` | `frontend/` | Dev server with live reload |
| `ng test` | `frontend/` | Unit tests |
| `ng lint` | `frontend/` | Lint |
| `ng build` | `frontend/` | Production build |
| `supabase functions serve` | `backend/` | Run Edge Functions locally |
| `supabase migration new <name>` | `backend/` | New SQL migration |

## 🗓️ Roadmap

| Sprint | Dates | Focus |
|---|---|---|
| Sprint 1 | Nov 27 – Dec 10, 2026 | Setup, CI, auth, roles, i18n, services and employees |
| Sprint 2 | Dec 11 – Dec 17, 2026 | Browse services/barbers, free slots, availability, validation |
| Sprint 3 (MVP) | Jan 13 – Jan 19, 2027 | Booking confirmation, barber schedule, accessibility |
| Sprint 4 | Jan 20 – Feb 2, 2027 | Billing, walk-ins, appointment management, audit log |
| Sprint 5 | Feb 3 – Feb 16, 2027 | Loyalty & rewards, reviews, analytics |

Work is tracked in Jira (project key **ECP**): 13 epics, 44 user stories.

## 🤝 Contributing

We use feature branches, pull requests and one required review. Read [CONTRIBUTING.md](CONTRIBUTING.md) before your first commit.

## 👥 Team

| Name | GitHub | Role |
|---|---|---|
| Ilian Adeleke | [@ilianadeleke](https://github.com/ilianadeleke) | Scrum Master Dev |
| Caue Argueiro Leite | [@cauealDEV](https://github.com/cauealDEV) | Product Owner Dev |
| Jacky Bolap | [@JackyKBK](https://github.com/JackyKBK) | Developer |
| Lazaro E. Sagarra Valdes| [@LazaroESV](https://github.com/LazaroESV) | Developer |
| William Marcotte | [@williammarcotte](https://github.com/williammarcotte) | Developer |

