# C4 L2 — CUST-06 container view (affected containers)

This is a focused update to the service architecture, not a replacement for the team's full system diagram.

```mermaid
flowchart LR
  customer[Customer] -->|HTTPS| ui[Angular SPA]
  ui -->|JWT, GET mine / POST cancel| gateway[API Gateway]
  gateway -->|JWT, REST| appointments[Appointments service]
  appointments --> adb[(appointments schema)]
  appointments -->|Internal shared key, GET barber contact| barbers[Barbers service]
  barbers --> bdb[(barbers schema)]
  appointments -->|SMTP, cancellation emails| mail[Mail provider]
  mail -->|Email| customer
  mail -->|Email| barber[Barber]