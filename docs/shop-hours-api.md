# SHOP-05 / MCBH-30 — Shop hours API

Owned by appointments-service (7004); clients use the API gateway (8080).

- `GET /api/v1/shop-hours`: public; returns `{"weeklyHours":[{"dayOfWeek":1,"openTime":"09:00:00","closeTime":"19:00:00","closed":false},...],"closedDates":[]}`. All seven days, ISO weekday numbering Monday=1, Sunday=7; dates include today and future dates, sorted. Local shop time is America/Toronto. Closed weekdays have null times.
- `PUT /api/v1/shop-hours`: Admin only; body `{"weeklyHours":[...]}` with exactly seven distinct weekdays; returns the full updated schedule. Open days require closing strictly after opening (400). Closed days clear both times. All rows are updated atomically.
- `POST /api/v1/shop-hours/closed-dates`: Admin only; body `{"closedDate":"YYYY-MM-DD","reason":null}`. Optional public-facing reason, max 255 characters. Today or future dates only. Returns 201; duplicate date 409.
- `DELETE /api/v1/shop-hours/closed-dates/YYYY-MM-DD`: Admin only; 204 or 404 if not found.

With `SECURITY_ENABLED=true`, JWTs are validated in the service as well as the gateway; configure Auth0 issuer and audience. Docker Compose passes the same flag to both. With `SECURITY_ENABLED=false`, shop-hours writes do not require a JWT for local development only. Never disable security in production. The standalone appointments-service defaults to security enabled. Service authorization does not trust client-supplied role headers. The new service security chain is scoped to shop-hours only; future appointment endpoints require their own authorization rules.

BARB-02/CUST-03: consume this schedule and apply closed-date overrides before weekly hours; do not allow slots outside the open interval. Those booking/availability restrictions are implemented by the consuming tickets, not by this management API. The seven default weekday rows are provisional and must be confirmed with the shop before real use. No example holidays are inserted by the migration; an administrator creates actual closures. Public closure reasons must not contain personal information.
