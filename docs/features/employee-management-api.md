# Employee management (SHOP-06)

`PUT /api/v1/barbers/{id}` requires ADMIN at the gateway and barbers-service.
It accepts the existing `EmployeeFormDTO` and returns `BarberResponseDTO` (200).
The role remains BARBER and the submitted status must equal the stored status.
The existing employee ID is preserved. Service IDs must reference active catalog services.
Commission shares must total 100. Changes apply to the current profile only.

The profile email is contact information; editing it does not change the linked Auth0 login or customers-service account email. BARB-02 self-service availability resolves the JWT subject through the existing customers-service account link, not the editable email. Only active employee profiles can use barber self-service, even if their Auth0 login and BARBER role remain active. Legacy or seeded accounts must be explicitly linked by an authorized operator using [the legacy account linking procedure](../operations/legacy-barber-account-linking.md); there is no email fallback. The internal lookup uses `POST /internal/barber-accounts/resolve` with the existing shared key and is not exposed by the gateway.

Errors: 401 without authentication, 403 without ADMIN, 404 for a missing employee,
409 for duplicate contact email or attempted status change, 422 for invalid fields,
503 when catalog validation is unavailable. No account provisioning occurs during editing.

## Barber photos (SHOP-07 / MCBH-71)

Use the dedicated photo endpoints instead of submitting an arbitrary URL in the employee form.
A regular profile edit preserves the currently stored photo, including a legacy URL; a non-null
different URL is rejected. See [storage configuration and testing](shop-image-storage.md).

## Deactivation

Both endpoints require ADMIN at the gateway and barbers-service.

- `GET /api/v1/barbers/{id}/deactivation-preview` returns `{ "upcomingAppointments": 0 }` (200).
- `DELETE /api/v1/barbers/{id}` changes status to INACTIVE and returns the existing profile (200). Repeating it is safe.
- If upcoming appointments exist, DELETE returns 409 unless `?confirmUpcoming=true` is supplied after the warning. The server checks again when deactivating.
- Missing employee IDs return 404. Unauthenticated or unauthorized requests return 401 or 403.

`UpcomingAppointmentsLookup` currently returns zero through `NoUpcomingAppointmentsLookup`.
CUST-04 must replace that implementation with the real appointment lookup. Reassignment and cancellation are outside SHOP-06.

No employee row, service association or Auth0 account is deleted. Inactive profiles remain in the admin list and are excluded from `/api/v1/barbers/active`. Reactivation is not supported by this ticket. Existing barbers-service JWT requirements remain in effect, including when the gateway runs without authentication. Historical appointment and earnings integration must preserve the employee identifier and commission snapshots when those features are implemented.
