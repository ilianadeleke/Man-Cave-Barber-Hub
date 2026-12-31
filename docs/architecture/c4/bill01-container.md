# C4 L2 — BILL-01 container view (affected containers)

This is a focused update to the service architecture, not a replacement for the team's full system diagram.

```mermaid
flowchart LR
  customer[Customer] -->|HTTPS| ui[Angular SPA]
  ui -->|JWT, REST| gateway[API Gateway]
  gateway -->|POST /api/v1/appointments| appointments[Appointments service]
  gateway -->|GET /api/v1/invoices/appointments/id| billing[Billing service]
  admin[Admin] -->|HTTPS| ui
  gateway -->|GET /api/v1/invoices, POST /api/v1/invoices/id/resend| billing
  appointments -->|GET /api/v1/customers/me| customers[Customers service]
  appointments -->|Internal shared key, POST /internal/invoices| billing
  billing -->|HTTPS| resend[Resend]
  resend -->|Email with PDF| customer
  appointments --> adb[(appointments schema)]
  billing --> bdb[(billing schema)]
```

If customers-service, billing-service or Resend is down, the appointment is still booked. See [Confirmation invoice](../../features/confirmation-invoice.md).
