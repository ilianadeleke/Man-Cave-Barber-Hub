# Error handling (SEC-02)

> *As a user, I want the app to show a clear message when something goes wrong so that I know what happened and do not lose my work.*

This page explains what's already in place and the **4 rules** every ticket follows. Most of it works without any code on your side.

## What happens when something fails

```
Angular ──X-Request-Id──▶ API gateway ──X-Request-Id + X-User-Id──▶ service
   ▲                                                                   │
   │   { code, message, fieldErrors, requestId, ... }                  │ log line with time,
   └───────────────────────────────────────────────────────────────────┘ requestId and user
```

1. The frontend's `errorInterceptor` adds an `X-Request-Id` to every API call.
2. The gateway keeps it and adds `X-User-Id` from the Auth0 token (a client can't fake it).
3. If the service fails, `GlobalControllerExceptionHandler` returns the standard error body and logs the error. The time, request ID and user are on the log line automatically:
   ```
   2026-12-08T14:02:11 WARN [requestId=3f2b8c1e-… user=auth0|abc123] … 409 SLOT_TAKEN on POST /api/v1/appointments: Slot already booked
   ```
4. The interceptor turns the response into an `AppError`, shows a toast in the user's language ("That time was just booked…" + "Reference: 3F2B8C1E"), and passes the `AppError` to your error callback.
5. A crash in the frontend itself (a bug, not an API call) is caught by `GlobalErrorHandler`. It shows a generic message and sends the error to the gateway log (`POST /api/v1/client-errors`).

To find what happened for a user: ask for the reference shown in the message, then search the logs for it (`docker compose logs | grep -i 3f2b8c1e`).

## The error body (every service)

```json
{
  "timestamp": "2026-12-08T14:02:11.123-05:00",
  "status": 409,
  "code": "SLOT_TAKEN",
  "path": "/api/v1/appointments",
  "message": "Slot already booked",
  "fieldErrors": {},
  "requestId": "3f2b8c1e-0000-4000-8000-000000000001"
}
```

- `code` is what the frontend translates. `message` is English for developers only; never show it to users.
- `fieldErrors` is filled for `@Valid` failures (`VALIDATION_FAILED`). SEC-01 shows these next to each field.

| Throw this | Status | Default code |
|---|---|---|
| `NotFoundException` | 404 | `NOT_FOUND` |
| `InvalidInputException` | 422 | `INVALID_INPUT` |
| `ConflictException` | 409 | `CONFLICT` |
| `@Valid` failure (automatic) | 422 | `VALIDATION_FAILED` |
| Database constraint broken (automatic) | 409 | `CONFLICT` (SQL details only in the log) |
| Anything else (automatic) | 500 | `UNEXPECTED` (stack trace only in the log) |

Each exception also takes a specific code: `throw new ConflictException("SLOT_TAKEN", "Slot already booked")`.

## The 4 rules

### 1. Give users a message that says what to do next

To add a message for your feature:

1. Backend: throw the exception with your code (`"SLOT_TAKEN"`).
2. Frontend: add the code to `MESSAGE_KEYS` in `core/errors/error-messages.ts` (`SLOT_TAKEN: 'errors.slotTaken'`).
3. Add `errors.slotTaken` to **both** `en.json` and `fr.json`. Say what happened **and** what to do: *"That time was just booked by someone else. Please pick another slot."*

Without a specific code, users still get a sensible message based on the status (404, 409...).

### 2. Never lose what the user typed

- **Don't reset a form when a save fails.** Only call `form.reset()` or navigate away in the success callback.
- On a form, show the error in the form instead of a toast: use `silentErrors()` and `<app-error-banner>`.

```ts
saveError = signal<AppError | null>(null);

save(): void {
  this.saveError.set(null);
  this.http.post('/api/v1/services', this.form.value, { context: silentErrors() }).subscribe({
    next: () => this.router.navigate(['/admin/services']),  // reset/leave only on success
    error: (error: AppError) => this.saveError.set(error),   // the form keeps its values
  });
}
```
```html
<form [formGroup]="form" (ngSubmit)="save()">
  <app-error-banner [error]="saveError()" (dismissed)="saveError.set(null)" />
  …
</form>
```

### 3. Never save half of something

If one action writes more than one row or table, put the whole thing in **one `@Transactional` service method**. If anything throws, nothing is saved.

```java
@Transactional
public AppointmentResponseModel book(AppointmentRequestModel request) {
    TimeSlot slot = timeSlotRepository.findById(request.slotId())
            .orElseThrow(() -> new NotFoundException("Slot " + request.slotId() + " not found"));
    if (slot.isBooked()) throw new ConflictException("SLOT_TAKEN", "Slot already booked");
    slot.setBooked(true);
    Appointment appointment = appointmentRepository.save(mapper.toEntity(request, slot));
    return mapper.toResponse(appointment);   // both saved, or neither
}
```

- **Calls to another service or to Resend can't be undone by a rollback.** Do them *after* your data is saved, and design for them failing. For example, if the invoice e-mail fails, keep the invoice, mark it as not sent, and let "Resend Invoice" retry it. Don't delete the invoice.
- A unique constraint is the safest guard against double-booking. If it's broken, the handler already returns 409.

### 4. Don't put personal data in logs

Log IDs, not names, e-mails, phone numbers or form contents (Quebec Law 25). The request ID and user ID are added for you.

## Implementation notes

**Backend (every service, `utils/exceptions/`)**
- `HttpErrorInfo`: `code` is the machine-readable code from `ErrorCodes` (the frontend translates it); `message` is English for developers and logs; `fieldErrors` maps a field name to its validation message (empty when the error isn't about a field); `requestId` matches the `X-Request-Id` header and the log lines.
- `ErrorCodes`: the codes shared by every service. A feature-specific code (e.g. `SLOT_TAKEN`) can be passed to an exception directly.
- `ConflictException`: the request is valid but clashes with the current state (e.g. a slot that was just booked). Returns 409.
- `RequestIdLoggingFilter`: puts the request ID and user ID (set by the gateway) in the logging MDC, so every log line of the request carries them, and returns the request ID in the `X-Request-Id` response header. Header values that aren't letters, digits or `. _ @ | : -` (max 128 characters) are dropped, so a client can't inject fake lines into the logs. The `logging.pattern.level` setting in each `application.yml` prints both values.
- `GlobalControllerExceptionHandler`: 4xx errors are logged as WARN without a stack trace, 5xx as ERROR with it. Database constraint errors (unique, foreign key) and concurrent edits (optimistic locking) return 409; the SQL details stay in the log.

**Gateway (`logging/`)**
- `RequestContextGlobalFilter`: for every routed request, keeps the `X-Request-Id` the frontend sent (or makes one) and returns it, and replaces `X-User-Id` with the user from the validated Auth0 token (`anonymous` when there is none), so a client can't pretend to be someone else.
- `ClientErrorController` (`POST /api/v1/client-errors`): writes browser errors to the gateway log with the time, user and request ID. Each field is cut to a fixed length and line breaks are removed, so one report is always one log line. It is open before login (rule in `SecurityConfig`), since crashes can happen on public pages.
- `CorsConfig` exposes `X-Request-Id` so the frontend can read it.

**Frontend (`core/errors/`, `shared/components/`)**
- `AppError`: `status` is 0 when the server couldn't be reached; `code` comes from the backend or is derived from the status; `messageKey` is the i18n key already chosen; `requestId` is the ID in the server logs (or null). The reference shown to users is its first 8 characters in capitals.
- `errorInterceptor`: only touches calls to `environment.apiUrl`. Use `silentErrors()` on a request to handle its error yourself instead of a toast.
- `ErrorService`: the same message is never shown twice at once (e.g. several calls failing while offline), and at most 3 are shown.
- `GlobalErrorHandler`: skips `AppError`s (the interceptor already showed them). It sends reports through `HttpBackend`, which skips the interceptors, so a failed report can't trigger another one. At most 5 reports per minute, and only the page path is sent (query strings can contain personal data).
- `app-error-toasts` is placed once in `app.html`. Messages stay until the user closes them, so screen-reader users and slower readers don't miss them.

## Where things are

| What | Where |
|---|---|
| Error body, exceptions, handler, request ID filter | `backend/<service>/…/utils/exceptions/` (same in every service) |
| Request ID / user ID forwarding, frontend error log | `backend/api-gateway/…/logging/` |
| `AppError`, interceptor, `ErrorService`, global handler | `frontend/src/app/core/errors/` |
| Toasts (already in `app.html`) and form banner | `frontend/src/app/shared/components/error-toasts/`, `error-banner/` |
| Messages | `errors` group in `en.json` / `fr.json` |

The error log (this page) is separate from the **audit log** (SEC-03): the error log records failures for developers, the audit log records who changed what for the admin.
