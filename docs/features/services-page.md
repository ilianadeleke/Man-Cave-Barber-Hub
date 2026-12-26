# Services page (MCBH-23 / CUST-01)

> *As a customer, I want to see the list of services, their prices and duration so that I can choose the service I want.*

This page explains how the public `/services` page works, the API it uses, and the choices behind it.

## API

| Endpoint | Who can call it | What it returns |
| --- | --- | --- |
| `GET /api/v1/services` | Anyone | Active services, sorted by category (in the order of `ServiceCategoryEnum`), then by name. |
| `GET /api/v1/services?category=HAIRCUT` | Anyone | The same list for one category. An unknown category returns 422. |
| `GET /api/v1/services/{serviceId}` | Anyone | One active service. 404 when it is unknown or hidden. |
| `GET /api/v1/services/all` | Admin | Every service, hidden ones included (admin page). |
| `GET /api/v1/invoices/tax-rates` | Anyone | `{ gstRate, qstRate }` in percent, or 204 when there are no billing settings. Flyway seeds them, so the Quebec rates are there from the start. |

- catalog-service sorts in Java: the repository returns active services by name, and a stable sort by category keeps that name order inside each category.
- The tax rates come from the billing settings the admin saves in **Settings > Billing**. The endpoint returns only the two rates; the rest of the billing settings stays admin only. It lives under `/api/v1/invoices`, so the gateway's existing billing route covers it.
- The gateway allows `GET /api/v1/services`, `GET /api/v1/services/{id}` and `GET /api/v1/invoices/tax-rates` without login. `GET /api/v1/services/all` is matched first, so it stays admin only.

## Badge and starting price

Admins set both in the service form (**Admin > Services**). They are stored in catalog-service (Flyway `V2__add_service_badge_and_price_from.sql`).

| Field | Rules | On the card |
| --- | --- | --- |
| `badge` | Optional, at most 20 characters, trimmed. A blank badge is saved as no badge. | A white label on the card's image, e.g. "Popular". |
| `priceFrom` | `true` or `false`. Missing in a request means `false`. | The price shows as "from $60", for services priced at consultation. |

Requests without these two fields still work: older clients get no badge and a fixed price.

## Page behaviour

- **Tabs.** Every category has a tab, so an empty category can say "Coming soon" instead of disappearing. Counts appear once the services have loaded.
- **Tabs that don't fit.** Arrow buttons appear on the side with hidden tabs. A mouse wheel over the tab row scrolls it sideways until it reaches an end, then the page scrolls as usual. Selecting a tab (click or keyboard) scrolls it into view.
- **Keyboard.** The tabs follow the WAI-ARIA tabs pattern: Left/Right move between tabs, Home and End jump to the first and last.
- **Search.** Looks in names and descriptions inside the selected tab. It ignores case and accents, so "coupe" finds "Coupé".
- **Prices.** Whole dollars show without cents ("$35"); other prices keep them ("$22.50"). `LocalCurrencyPipe` takes an optional `digitsInfo`, like Angular's currency pipe.
- **Tax line.** Shows the saved GST and QST rates in the current language's number format. If the rates are not saved or cannot be loaded, it says "Prices before tax."
- **Book.** Opens `/customer/book?serviceId=…` with the service already chosen (see [Booking an appointment](booking.md)). Visitors see it (it leads to log in) and so do customers. Signed-in admins and barbers don't, because `/customer/book` is for customers only, like "Book now" in the header.
- **Icons.** Each card shows a line icon for its category. They are decorative (`aria-hidden`); the card already names the service.

## Translation files and caching

`/i18n/en.json` and `fr.json` keep the same name on every build, unlike the JavaScript files. nginx sends them with `Cache-Control: no-cache`, so browsers check for a new copy instead of showing raw keys after new text is added.

## Tests

- Unit tests cover the tabs, search, keyboard, error and retry, and the Book button for staff.
- `frontend/e2e/services.e2e.ts` covers the full customer flow: browse, filter, search, book. It also checks the page without saved tax rates and the admin view.
- The customer E2E test uses `test.slow()`: it runs first against a cold `ng serve`, which can take most of the default 30 seconds on Windows.

Run them with:

```bash
cd frontend
npx ng test --include src/app/features/services
npx playwright test e2e/services.e2e.ts
```
