# Employee management (SHOP-06)

`PUT /api/v1/barbers/{id}` requires ADMIN at the gateway and barbers-service.
It accepts the existing `EmployeeFormDTO` and returns `BarberResponseDTO` (200).
The role remains BARBER and the submitted status must equal the stored status.
The existing employee ID is preserved. Service IDs must reference active catalog services.
Commission shares must total 100. Changes apply to the current profile only.

The profile email is contact information; editing it does not change the linked Auth0 login or customers-service account email. Account identity synchronization is outside SHOP-06.

Errors: 401 without authentication, 403 without ADMIN, 404 for a missing employee,
409 for duplicate contact email or attempted status change, 422 for invalid fields,
503 when catalog validation is unavailable. No account provisioning occurs during editing.
    