# Booking an appointment (CUST-03 / CUST-04a / MCBH-25 / MCBH-<id>)

Back to [Documentation guide](../documentation.md)

> *As a customer, I want to see a booking confirmation screen so that I can review my choices and make changes if necessary before confirming.*

Customers book on one page, `/customer/book`: they choose a service, a barber and a time, check the summary and confirm. They then land on a confirmation page for that appointment. This doc covers both pages, the API behind them and how the price is kept. Blocking a booked time for other customers is CUST-04b ([MCBH-73](#known-limits)).

## The booking page

`/customer/book` is part of the customer area (`CustomerLayout`, with the side menu "Book an appointment" and "My account"). It is for `CUSTOMER` only and needs a verified email (`emailVerifiedGuard`). Every "Book" link (header, footer, home page, services page, barbers page) points to it; `/book` no longer exists.

| Step | What the customer sees |
| --- | --- |
| 1. Choose a service | Active services with price (before tax) and duration. |
| 2. Choose a barber | "No preference" and the barbers who offer the service, each with their first free time on the chosen day ("Next: 10:00 a.m."). |
| 3. Select a date and time | One week at a time (Monday to Sunday, no going back before this week). Each day is **Open**, **Off** (nobody works), **Full** or past. Times are split into morning and afternoon; times in the barber's day that can't be booked (break, time off, already started) stay visible, crossed out and disabled. |
| Booking summary | Service, barber, date, time, address, subtotal, GST, QST and the estimated total. **Confirm booking** is the only thing that saves; **Clear selection** starts over. |

Rules:

- **Nothing is saved before Confirm.** Every choice can be changed in any order. Changing the service or barber keeps the other choices; if the chosen time isn't free any more with the new choice, the page says so and asks for another time.
- **The URL keeps the choices** (`serviceId`, `barberId`, `date`, `time`, and `slotBarberId` for No preference), so a refresh keeps them and the services page can open the page with a service chosen (`/customer/book?serviceId=…`).
- **No preference** shows everyone's times. The booking goes to the first barber free at that time (by name); the summary then shows who it is.
- **Without saved tax rates** the summary shows the price before tax only.
- **The banner** uses a colour for now. To use a picture, set `--booking-hero-image` in `booking-page.css`, for example `--booking-hero-image: url('/images/booking-hero.jpg');`. The dark overlay keeps the text readable.
- **Errors** are shown in the page (`silentErrors()`), so the customer keeps their choices: a section that can't load has a "Try again" button, and a failed Confirm shows a message in the summary and keeps every choice.

## The confirmation page

After Confirm, the customer lands on `/customer/book/confirmed/:appointmentId` (`BookingConfirmation`, from the Figma "Booking confirmed" frame):

- "Booking confirmed", "You're all set, <first name>." and "See you <date> at <time>".
- A card with the barber's photo (or initials), "<service> with <barber>", the date, time and duration, the price **before tax as it was booked**, the address and **Book another appointment**.
- A message that the confirmation invoice was emailed, with its number and the address it went to, or that it couldn't be sent. See [Confirmation invoice](confirmation-invoice.md).
- "Estimated total <total> (tax included) · Payment is made in the shop on the day of your visit."

The page reads the appointment from the API, so a refresh or the same link later shows it again. It shows another customer's appointment as "We couldn't find this appointment". The first name comes from the customer's profile; without it the title is just "You're all set." The banner colour is set the same way as on the booking page, with `--confirmation-hero-image` in `booking-confirmation.css`.

Parts of the Figma frame that need features we don't have yet are left out: Reschedule, the add-on offer (beard trim), the text reminder, loyalty points, and the barber's title and years.

## API

All of these go through the gateway; the full table is in [`backend/README.md`](../../backend/README.md#booking-an-appointment-mcbh-25--cust-04a).

| Endpoint | Who | Used for |
| --- | --- | --- |
| `GET /api/v1/appointments/slots/week?serviceId=&from=` | `CUSTOMER` | The week on the page: each day's working hours and free slots for every barber who offers the service, plus the service's price, duration and `stepMinutes`. |
| `GET /api/v1/appointments/slots?serviceId=&barberId=&date=` | `CUSTOMER` | One day (kept from MCBH-25). |
| `POST /api/v1/appointments` | `CUSTOMER` with a verified email | Saves the appointment. Body: `{ serviceId, barberId, date, startTime }`. 201, or 422 when a field is missing or the time isn't one the slot list offers. |
| `GET /api/v1/appointments/{appointmentId}` | `CUSTOMER` | The confirmation page. 404 when the appointment belongs to someone else. |

Slots start every **30 minutes** (`SlotService.STEP_MINUTES`) and last as long as the service. A slot is free when it fits in the barber's hours and the shop's hours and avoids the barber's break and time off. Booked times come from `BookedSlotsProvider`, which returns none for now (`NoBookedSlotsProvider`).

## Saving an appointment

1. appointments-service checks that the time is one the slot list offers (same rules as the list), so the API can't book a time outside the barber's day or off the grid.
2. It saves the appointment with a **copy** of the service name, price and duration and of the barber's name. Later price or name changes in the catalog don't change existing appointments.
3. The customer is the token's subject (`customer_sub`), or the gateway's `X-User-Sub` header when appointments-service runs with security off. A customer ID in the body is ignored.

## Known limits

- **CUST-04b (MCBH-73)** is next: a booked time still shows as free and can be booked again, also by another customer. That ticket blocks booked times, refuses two bookings of the same barber at the same time in the database, and tells the customer when their time was just taken.
- Customers can't see, change or cancel their appointments yet; "My account" opens the existing customer dashboard.
- barbers-service still uses `NoUpcomingAppointmentsLookup` and `NoAppointmentConflictChecker` (always 0). They should ask appointments-service in a follow-up.
- Locally, the appointment endpoints need either `SECURITY_ENABLED=true` or an `X-User-Sub` header, because the customer comes from the token.

## Where things are

| What | Where |
| --- | --- |
| Pages, summary card, booking rules | `frontend/src/app/features/booking/` (`booking-page/`, `booking-summary/`, `booking-confirmation/`, `booking.logic.ts`) |
| Customer side menu | `frontend/src/app/features/customer/customer-layout/` |
| Slots and week | `appointments-service/.../businesslayer/slots/SlotService.java` |
| Saving and reading appointments | `appointments-service/.../businesslayer/appointments/`, `presentationlayer/appointments/` |
| Table | `appointments-service/src/main/resources/db/migration/V2__create_appointments.sql` |
| E2E test | `frontend/e2e/booking.e2e.ts` |
