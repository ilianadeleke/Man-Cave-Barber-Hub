# Confirmation invoice (BILL-01 / MCBH-38)

Back to [Documentation guide](../documentation.md)

> *As a customer, I want to receive a confirmation invoice by email when I book an appointment so that I have a record of my booking and its estimated price.*

This doc covers how the invoice is created and emailed, and how to try it locally.

## How it works

1. appointments-service saves the appointment, then calls `POST /internal/invoices` on billing-service with the shared key. The email comes from the customer's token and the name from customers-service.
2. billing-service saves the invoice with the next number (`INV-1000`, `INV-1001`…) and a **copy** of the shop's information, tax rates and prices. Later changes in the settings don't change it.
3. It answers right away with the invoice `PENDING`, so the customer doesn't wait for Resend. In the background (`@Async`), it builds the PDF, sends it through Resend and marks the invoice `SENT` or `FAILED`.
4. The confirmation page asks `GET /api/v1/invoices/appointments/{appointmentId}` and tells the customer that the invoice is being sent. It asks again every 2 seconds until the invoice was sent or couldn't be sent.

Rules:

- A booking never fails because of the invoice. If billing-service is down or the email is refused, the appointment stays booked.
- An invoice still `PENDING` after a minute is shown as not sent (the service stopped before it finished). When billing-service stops normally, it first waits up to 20 seconds for emails in progress.
- One invoice per appointment. Asking twice returns the first one and sends nothing.
- The invoice itself is not shown in the app. The page only gets the number, the email address and whether it was sent.
- The email and the PDF are in the language the customer was using (English or French).
- GST and QST are each rounded to the cent (half up), like `invoice-math.ts`.
- The GST and QST numbers are left out while the admin hasn't saved them.

## Try it locally

Add these to `.env`, then restart the stack:

| Name | Value |
| --- | --- |
| `SHOP02_INTERNAL_KEY` | The shared key. Without it, no invoice is created. |
| `RESEND_API_KEY` | A key from the Resend dashboard. Without it, invoices are saved as `FAILED`. |
| `RESEND_FROM_EMAIL` | `onboarding@resend.dev` until a domain is verified. It only delivers to the email of the Resend account, so book with a customer who uses that email. |
| `APP_URL` | Where "View my booking" goes. Default: `http://localhost:4200`. |

To use another domain, verify it in Resend and change `RESEND_FROM_EMAIL`. No code changes.

The tests write sample PDFs and emails to `backend/billing-service/build/sample-invoices/`.

## Resend an invoice

An admin can find any invoice and send it again: see [Resending an invoice](invoice-resend.md).

## Known limits

- If billing-service is down during a booking, the appointment has no invoice, and nothing creates it later.
- The email says to call the shop to change a visit, because customers can't reschedule in the app yet.

## Where things are

| What | Where |
| --- | --- |
| Invoice, PDF, email | `billing-service/.../businesslayer/invoices/`, `src/main/resources/email/` |
| Resend call | `billing-service/.../domainclientlayer/ResendClient.java` |
| Request after a booking | `appointments-service/.../businesslayer/appointments/InvoiceRequester.java` |
| Message on the page | `frontend/src/app/features/booking/booking-confirmation/` |
