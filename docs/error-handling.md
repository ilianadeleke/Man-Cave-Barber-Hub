# Error handling (MCBH-21 / SEC-02)

> *As a user, I want the app to show a clear message when something goes wrong so that I know what happened and do not lose my work.*

SEC-01 (form validation) stops bad input. SEC-02 handles everything that fails anyway: a server that is down, a conflict, a bug. This page explains what's already in place and the **4 rules** every ticket follows.

## What happens when something fails

```
Angular ──X-Request-Id──▶ API gateway ──X-Request-Id + X-User-Sub──▶ service
   ▲                                                                   │
   │   { timestamp, status, path, message, fieldErrors, requestId }    │ log line with time,
   └───────────────────────────────────────────────────────────────────┘ requestId and user
```

1. The frontend's `errorInterceptor` adds an `X-Request-Id` to every API call.
2. The gateway keeps it (`RequestIdWebFilter`, which runs before security, so every response gets one). `UserHeadersFilter` (MCBH-15) adds `X-User-Sub` from the Auth0 token. Errors the gateway makes itself (401, 403, unknown route, service down) are logged there with the request ID.
3. If the service fails, `GlobalControllerExceptionHandler` returns the error body with `message` already translated (from `messages.properties` / `messages_fr.properties`, picked by `Accept-Language`) and logs the error. The time, request ID and user are on the log line automatically:
   ```
   2026-12-08T14:02:11 WARN [requestId=3f2b8c1e-… user=auth0|abc123] … 409 on POST /api/v1/customers/signup: error.customer.emailTaken
   ```
4. The interceptor then shows the user what happened, with either a full error page or a toast. The original `HttpErrorResponse` is passed on to your error callback unchanged.

   | The call fails with | Without `silentErrors()` | With `silentErrors()` |
   |---|---|---|
   | 401, user logged in | Session expired page | Session expired page |
   | 401, not logged in | Toast | Nothing |
   | 403 | Access denied page | Nothing |
   | 5xx | Server error page, with the real status and "Reference: 3F2B8C1E" | Nothing |
   | No network (status 0) | No connection page | Nothing |
   | Any other error (404, 409, 422…) | Toast: the service's translated `message` (or our own EN/FR message) and the reference | Nothing |

   An error page keeps the URL the user was on in the address bar, so a refresh or "Try again" loads that page again. No toast is shown with it.
5. A crash in the frontend itself (a bug, not an API call) is caught by `GlobalErrorHandler`. It shows a generic message and sends the error to the gateway log (`POST /api/v1/client-errors`).

To find what happened for a user: ask for the reference shown in the toast or on the Server error page, then search the logs for it (`docker compose logs | grep -i 3f2b8c1e`).

## The error body (every service)

Errors made by the gateway itself (404 for an unknown route, 503 when a service is down, 504 when it doesn't answer in time) use Spring Boot's format instead: `{ timestamp, path, status, error, requestId }`, with our request ID. 401 and 403 from the gateway have an empty body. The frontend shows its own message for all of these.

```json
{
  "timestamp": "2026-12-08T14:02:11.123-05:00",
  "status": 409,
  "path": "/api/v1/customers/signup",
  "message": "An account already uses this email address.",
  "fieldErrors": { "email": "An account already uses this email address." },
  "requestId": "3f2b8c1e-0000-4000-8000-000000000001"
}
```

| Throw this (with a message key) | Status |
|---|---|
| `NotFoundException("error.service.notFound")` | 404 |
| `InvalidInputException("error.…")` | 422 |
| `ConflictException("error.…")`, or `ConflictException("error.…", "field")` to put it on a field | 409 |
| `@Valid` failure (automatic, SEC-01) | 422, with `fieldErrors` |
| Unreadable JSON or a wrong parameter type (automatic) | 422 |
| Duplicate value, i.e. a unique constraint (automatic) | 409 |
| Any other database constraint: NOT NULL, foreign key, value too long (automatic) | 500 (it's a bug); logged as ERROR with the SQL state, constraint and code location |
| Other Spring request errors: wrong `Content-Type`, missing parameter or header, `ResponseStatusException` (automatic) | their own 4xx status |
| Two people saved the same record at once, i.e. an optimistic lock (automatic) | 409 |
| A database lock timeout or deadlock (automatic) | 500, with the stack trace |
| The browser disconnected before the answer was sent (automatic) | nothing sent, logged at DEBUG |
| Unknown path (automatic) | 404, logged at DEBUG |
| Anything else (automatic) | 500, stack trace only in the log |

customers-service also has `FieldValidationException`, `UnauthorizedException`, `ForbiddenException` and `ExternalServiceException` (503).

## The 4 rules

### 1. Give users a message that says what to do next

Add your key to **both** `messages.properties` and `messages_fr.properties` of your service, then throw it:

```properties
error.appointment.slotTaken=That time was just booked by someone else. Please pick another slot.
```
```java
throw new ConflictException("error.appointment.slotTaken");
```

Say what happened **and** what to do. Network, gateway and 5xx messages are already handled by the frontend (`errors` group in `en.json` / `fr.json`).

### 2. Never lose what the user typed

- **Don't reset a form when a save fails.** Only reset it or navigate away in the success callback.
- A form shows its own errors, so its calls use `silentErrors()`: no toast, and no Server error, No connection or Access denied page replaces the form and loses what was typed. The one exception is a 401 for a logged-in user, which always opens Session expired, because an expired session can't be fixed on the page.
- **Background calls that aren't the page's main data must use `silentErrors()` too** (suggestions, counts, optional panels), or one failure replaces the whole page. Handle the error where the call is made, for example by hiding that section, as the Page not found suggestions do.
- Field errors go under each field with `applyApiFieldErrors()` (`core/auth/form-errors.ts`, SEC-01). A general error can use `<app-error-banner>`, or a message like the auth pages do.

```ts
saveError = signal<AppError | null>(null);

save(): void {
  this.saveError.set(null);
  this.http.post('/api/v1/services', this.form.value, { context: silentErrors() }).subscribe({
    next: () => this.router.navigate(['/admin/services']),
    error: (error: unknown) => {
      if (error instanceof HttpErrorResponse && !applyApiFieldErrors(this.form, readApiError(error), {})) {
        this.saveError.set(toAppError(error));
      }
    },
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

If one action writes more than one row or table, put the writes in **one `@Transactional` method**. If anything throws, nothing is saved.

- **Calls to Auth0, Resend or another service can't be undone by a rollback.** Keep them out of the transaction, so a slow call doesn't hold a database connection (each service only has 3), and give the HTTP client a timeout. `CustomerServiceImpl.signUp()` + `CustomerAccountWriter` (MCBH-15) is the example to copy: call Auth0, save in a short transaction in another bean, and undo the Auth0 user if the save fails.
- If an email fails after the data is saved, keep the data and mark the email as not sent (e.g. "Resend Invoice"), instead of deleting it.
- A unique constraint is the safest guard against duplicates. If it's broken, the handler already returns 409.

### 4. Don't put personal data in logs

Log IDs, not names, emails, phone numbers or form contents (Quebec Law 25). The request ID and user are added for you. Database constraint errors are logged with the constraint name and SQL state only, because the database's message contains the row's values. Frontend crash reports send only the error's name and stack frames, because the message can contain user input.

## Implementation notes

**Backend (every service, `utils/exceptions/`)**
- `RequestIdLoggingFilter`: puts the request ID and `X-User-Sub` in the logging MDC and returns the request ID in the `X-Request-Id` header. Values that aren't letters, digits or `. _ @ | : -` (max 128 characters) are dropped, so a client can't inject fake log lines. `logging.pattern.level` in each `application.yml` prints both values.
- `GlobalControllerExceptionHandler`: translates the message key with `MessageSource` (a key that isn't found is returned as is). 4xx errors are logged as WARN with the key, 5xx as ERROR with the stack trace. `spring.messages.fallback-to-system-locale: false` keeps English as the default on a computer set to French.

**Gateway (`logging/`)**
- `RequestIdWebFilter` (a `WebFilter` that runs before Spring Security): keeps the `X-Request-Id` the frontend sent (or makes one), forwards it and returns it on every response. When the gateway answers with an error itself (not a service's answer), it logs the status, path and request ID.
- `UnreachableServiceGlobalFilter`: when a service is down (connection refused, or its container name doesn't resolve), the gateway answers **503** instead of Spring Cloud Gateway's default 500, so the frontend shows "unavailable, try again in a few minutes". It logs every failure of a request sent to a service with its request ID: **503** (unreachable), **504** when a service doesn't answer within the gateway's 30-second response timeout, and any other failure (for example a dropped connection) with its type (`spring.cloud.gateway.httpclient` in the gateway's `application.yml`; connect timeout 5 seconds).
- `GatewayErrorAttributes`: puts our request ID (not Spring's internal one) in the body of errors the gateway makes itself.
- `ClientErrorController` (`POST /api/v1/client-errors`): writes browser errors to the gateway log with the time, user and request ID. The user is known when they're logged in, because the report sends their access token. Fields are cut to a fixed length and all control and line-separator characters are removed, so one report is one log line. It's open before login (`SecurityConfig`), since crashes can happen on public pages.
- `CorsConfig` exposes `X-Request-Id` so the frontend can read it.

**Frontend (`core/errors/`, `shared/components/`)**
- `toAppError()` turns an `HttpErrorResponse` into what the toast and banner show: the service's `message` for a 4xx error from a service, otherwise our own message key from the status.
- `errorInterceptor`: only touches calls to `environment.apiUrl`, and runs after Auth0's interceptor.
- `ErrorService`: the same message is never shown twice at once; a repeat updates the toast to the newest reference. At most 3 are shown. Messages stay until the user closes them.
- `GlobalErrorHandler` also recognises Auth0 session errors (`login_required`, `missing_refresh_token`, `invalid_grant`…, e.g. a refresh token that expired): it shows "Your session has expired" and sends no crash report.
- `<app-error-banner>` is a building block for forms; no page uses it yet.
- `GlobalErrorHandler`: skips `HttpErrorResponse` (the interceptor handled it). The toast for a crash shows the same reference as the report sent to the gateway. Reports go through `HttpBackend`, so a failed report can't trigger another one; the access token is added by hand when the user is logged in. At most 5 per minute, and only the page path, the error name and the stack frames are sent.

## Known limits

These are known and accepted for now; each one has a reason or an owner.

| Limit | Why / follow-up |
|---|---|
| `POST /api/v1/client-errors` has no server-side rate limit | The browser sends at most 5 reports a minute and each field is cut to a fixed length. A per-IP limit needs Redis (Spring Cloud Gateway's limiter) or a custom counter. Follow-up ticket. |
| The gateway logs a refused request (401/403) with its request ID, but not the user | Spring Security answers before the logging filter can see who the user is. A 401 has no user anyway. |
| A 401 for someone who isn't logged in shows the toast "Your session has expired. Please log in again." | A logged-in user gets the Session expired page instead, even on a `silentErrors()` call. The wording for visitors is to be agreed with AUTH-03 (MCBH-46, session timeout). |
| With `SECURITY_ENABLED=false`, the user in the logs is whatever `X-User-Sub` the client sent | Development only. Deployment must set `SECURITY_ENABLED=true` (see `.env.example`). The services' ports are also published on the host in `docker-compose.yml`, so the gateway can be bypassed; follow-up `conf/` ticket to bind them to `127.0.0.1`. |
| Unexpected 500 errors are logged with the full stack trace | Exception messages from libraries could contain data. Don't put personal data in exception messages you throw (rule 4). |
| The request ID is kept per thread (logging MDC) | Work on another thread (`@Async`, `CompletableFuture`, scheduled jobs) logs without it. Copy the MDC into the task if you add async work. |
| Some general messages from MCBH-15 don't say what to do next ("The request is invalid.", "This record already exists.") | Wording to agree with the customers-service owner. |
| The signup, profile and verify-email pages (MCBH-15) show their own messages, without a reference | They use `silentErrors()` so there's no double message. Showing the reference there is a follow-up with the page owner. |
| A wrong parameter type (e.g. a non-UUID in a path) returns 422, like an unreadable body | Kept from MCBH-15 for consistency. |
| The error handler, filter and tests are copied in all 7 services | Each service is built on its own in Docker. A shared `common-errors` module would stop the copies drifting apart. Follow-up ticket. |

## Where things are

| What | Where |
|---|---|
| Error body, exceptions, handler, request ID filter | `backend/<service>/…/utils/exceptions/` (same in every service) |
| Messages | `backend/<service>/src/main/resources/messages*.properties`; `errors` group in `frontend/public/i18n/*.json` |
| Request ID, frontend error log | `backend/api-gateway/…/logging/` |
| User headers | `backend/api-gateway/…/config/UserHeadersFilter.java` (MCBH-15) |
| Interceptor, `ErrorService`, global handler | `frontend/src/app/core/errors/` |
| Toasts (in `app.html`) and form banner | `frontend/src/app/shared/components/error-toasts/`, `error-banner/` |

The error log (this page) is separate from the **audit log** (SEC-03): the error log records failures for developers, the audit log records who changed what for the admin.
