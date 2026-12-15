# C4 L2 — BARB-02 container view (affected containers)

This is a focused update to the service architecture, not a replacement for the team's full system diagram.

```mermaid
flowchart LR
  barber[Barber / Admin / Customer] -->|HTTPS| ui[Angular SPA]
  ui -->|JWT, REST| gateway[API Gateway]
  ui -->|GET shop hours| gateway
  gateway -->|JWT, REST| barbers[Barbers service]
  gateway -->|REST| appointments[Appointments service]
  barbers -->|GET /api/v1/shop-hours| appointments
  barbers --> bdb[(barbers schema)]
  appointments --> adb[(appointments schema)]
```

barbers-service reads the shop's weekly hours from appointments-service (SHOP-05) on every weekly-hours save. If appointments-service is down, the save is refused with a 503 and nothing changes.