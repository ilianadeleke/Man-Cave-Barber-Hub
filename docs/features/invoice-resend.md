# Resending an invoice (BILL-03 / MCBH-40)

Back to [Documentation guide](../documentation.md)

> *As an admin, I want to resend an invoice so that a customer who didn't get it can still have it.*

This doc covers the `/admin/invoices` page. How invoices are created and emailed is in [Confirmation invoice](confirmation-invoice.md).

## How it works

1. The page shows the 50 newest invoices. The admin can search by customer name or invoice number, by appointment date, or both.
2. **Resend** sends the invoice to the customer's address in one click. **Change email** asks for another address first. If the invoice has no address, Resend asks for one too.
3. billing-service sends the email before it answers, so the page can say whether it was sent.

## Rules

- The PDF is built from the saved invoice, so the number, prices and taxes don't change.
- When the email is sent to another address, that address replaces the one on the invoice. The customer's profile doesn't change.
- When a resend fails, the address stays the same, and an invoice that was already `SENT` stays `SENT`.
- An invoice still being sent for the first time can't be resent (409). After a minute it counts as not sent, and it can.
- Each resend has its own Resend idempotency key. With the first email's key, Resend would ignore the second email for 24 hours.
- Admins only: the gateway checks the role on both endpoints (see [backend/README.md](../../backend/README.md#confirmation-invoice-mcbh-38)).

## Known limits

- `SENT` means that Resend accepted the email. A bounce isn't detected.
- The search is accent-sensitive: "Lea" doesn't find "Léa".
- `onboarding@resend.dev` only delivers to the email of the Resend account. Resending to customers needs the verified domain of BILL-01.

## Where things are

| What | Where |
| --- | --- |
| Endpoints | `billing-service/.../presentationlayer/invoices/AdminInvoiceController.java` |
| Search and resend | `billing-service/.../businesslayer/invoices/InvoiceResendService.java`, `InvoiceSearch.java` |
| Page and dialog | `frontend/src/app/features/admin/invoices-page/`, `resend-invoice-dialog/` |
