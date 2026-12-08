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

Errors: throw `NotFoundException`, `InvalidInputException` or `ConflictException` (optionally with a code
such as `"SLOT_TAKEN"`) and let the handler build the response. See [`docs/error-handling.md`](../docs/error-handling.md).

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
