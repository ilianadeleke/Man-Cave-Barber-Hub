# C4 L2 — SHOP-02 container view (affected containers)

This is a focused update to the service architecture, not a replacement for the team's full system diagram.

```mermaid
flowchart LR
  admin[Admin / Customer] -->|HTTPS| ui[Angular SPA]
  ui -->|JWT, REST| gateway[API Gateway]
  gateway -->|JWT, REST| barbers[Barbers service]
  gateway -->|REST| catalog[Catalog service]
  barbers -->|Internal shared key, REST| accounts[Customers service]
  barbers -->|GET active services| catalog
  accounts -->|Management and Authentication API| auth0[Auth0]
  barbers --> bdb[(barbers schema)]
  accounts --> cdb[(customers schema)]
  catalog --> sdb[(catalog schema)]
```

Only the service-side clients receive the internal key. `/internal/barber-accounts` is not a public gateway route. See [integration notes](../../features/shop02-integration.md) for failure handling and deployment constraints.
