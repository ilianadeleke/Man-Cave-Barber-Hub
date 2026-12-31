# My appointments: view and cancel (CUST-06)

Back to [Documentation guide](../documentation.md)

> *As a customer, I want to see my upcoming appointments and cancel one if needed so that I can manage my bookings without calling the shop.*

The customer's **My account** page (`/customer`) shows their next visit, their other upcoming visits, and their past and cancelled visits. An upcoming visit can be cancelled online until the shop's deadline.

## The page

| Part | What the customer sees |
| --- | --- |
| Next visit | Date and time, service, barber (photo or initials), duration and price before tax. **Cancel visit** while it can still be cancelled online, with "You can cancel online until …"; otherwise "It's too late to cancel online. Please call the shop." No upcoming visit: an invitation to book. |
| Other upcoming visits | A table (date, service, barber, price) with **Cancel visit** on each row, or "Call the shop to cancel". |
| Past and cancelled visits | Newest first, with the status **Past** or **Cancelled**. |
| Policy line | "You can cancel online up to 24 hours before your visit." (the admin's setting). |

**Cancel visit** opens a confirmation dialog. **Keep my visit** has the focus, so Enter or Escape never cancels by mistake. After a cancellation the page says so and loads the list again. If the server refuses (too late, already cancelled), the dialog says why and the list is refreshed behind it. Errors stay in the page (`silentErrors()`).

The Figma also shows reward points and a purchase history: those come with the reward stories (MCBH-52, MCBH-54) and invoices (MCBH-38).

## API (appointments-service, through the gateway)

| Method and path | Who | Result |
| --- | --- | --- |
| `GET /api/v1/appointments/mine` | `CUSTOMER` | `{ cancellationNoticeHours, upcoming[], history[] }`. Each item has `cancellable` and `cancelDeadline` (shop time, `yyyy-MM-ddTHH:mm`). |
| `GET /api/v1/shop-hours/cancellation-policy` | `ADMIN` | `{ noticeHours, updatedAt }` for Settings > Cancellations. |
| `PUT /api/v1/shop-hours/cancellation-policy` | `ADMIN` | Body `{ noticeHours }`, a whole number from 0 to 168 (`422` otherwise). It lives under `/shop-hours`, so it uses that gateway route and admin rule. |
| `POST /api/v1/appointments/{id}/cancel` | `CUSTOMER` (no verified email needed) | `200` with the cancelled appointment. `404` if it isn't the customer's own, `409` if already cancelled, `422` once the deadline has passed. |

Rules:

- **Only their own.** The customer always comes from the token. Another customer's appointment answers `404`, so an ID reveals nothing.
- **The deadline** is the shop's notice before the start: the admin sets it in **Settings > Cancellations** (default `24` hours, from `0` to `168`). It is stored in `shop_policies` (one row) and applies right away to every upcoming visit, because it is checked when the customer cancels. Times are the shop's local time (America/Toronto).
- **The row is kept**: status `CANCELLED` and `cancelled_at` (migration `V3`). It shows in the history, and CUST-04b (MCBH-73) must count only `BOOKED` appointments as taken, so the time is free again for other customers.
- **Emails.** After a cancellation the customer gets an email in their language (from `Accept-Language`) and the barber gets one in French and English. The customer's address is the token's `https://mancave-barberhub/email` claim. The barber's comes from barbers-service's internal `GET /internal/barbers/{id}/contact`, protected by `SHOP02_INTERNAL_KEY` and never routed by the gateway. Without `MAIL_HOST` nothing is sent (local, previews), and a failed email never undoes the cancellation. Logs contain IDs only.

## Settings (appointments-service)

| Variable | Default | Purpose |
| --- | --- | --- |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | empty, `587`, empty, empty, `noreply@mancave-barberhub.com` | SMTP for the cancellation emails (same variables as the backup alerts). |
| `SHOP02_INTERNAL_KEY` | empty | Same key as barbers-service, to read the barber's email. |

With Resend, use its SMTP relay: `MAIL_HOST=smtp.resend.com`, `MAIL_USERNAME=resend`, `MAIL_PASSWORD=` the Resend API key, and a `MAIL_FROM` on a domain verified in Resend.

Architecture: [C4 L2: CUST-06 container view](../architecture/c4/cust06-container.md).