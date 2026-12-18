# Shop image storage (MCBH-71 / SHOP-07)

The application continues to use Auth0 and its existing PostgreSQL database. Supabase Storage is
an independent file store; no database migration or Supabase Auth setup is required.

## One-time team setup

1. Create a dedicated Supabase project owned by the team (free tier is sufficient for initial testing).
2. Open Storage and create a **public** bucket named `shop-images`. Set the bucket upload limit
   to 2 MB and allowed MIME types to `image/jpeg`, `image/png`, and `image/webp`.
3. Do not grant anonymous/public insert, update or delete policies. Public access is only for image
   delivery to visitors. The backend performs all modifications.
4. In Project Settings / API Keys, create a backend secret key (`sb_secret_...`). Keep the key
   out of Angular, screenshots, chat, source control, and logs.
5. In the existing ignored root `.env` file, add the following values (replace placeholders):

   ```dotenv
   SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
   SUPABASE_STORAGE_SECRET_KEY=YOUR_SERVER_ONLY_SECRET
   SUPABASE_STORAGE_BUCKET=shop-images
   SUPABASE_STORAGE_NAMESPACE=local-yourname
   ```

   The namespace must be unique for each independent database. Use a different namespace if running
   a second isolated stack. Do not switch namespaces for the same persisted database without migrating
   its objects. For GitHub Actions, the repository maintainer must set the repository secrets
   `SUPABASE_URL` and `SUPABASE_STORAGE_SECRET_KEY`. Demo and preview workflows use the
   Compose project name (`demo`, `pr-N`) as the namespace. No credentials are passed to the frontend.

The app still starts with missing storage credentials; attempts to upload return 503 and existing
photos and other employee flows remain available. When credentials are set, rebuild/recreate the
barbers service and frontend (the Nginx request limit has also changed).

## API

| Method | Route | Request | Success |
| --- | --- | --- | --- |
| PUT | `/api/v1/barbers/{id}/photo` | multipart/form-data, part `file` | 200, BarberResponseDTO |
| DELETE | `/api/v1/barbers/{id}/photo` | None | 200, BarberResponseDTO (null photo URL) |

Both require ADMIN at the gateway and barbers service. 401 unauthenticated, 403 forbidden,
404 missing barber, 413 multipart file over the limit, 422 invalid/missing image,
503 missing or unavailable Storage. All app-provided validation messages support EN and FR.
Valid image bodies are capped at 2 MiB (2,097,152 bytes); the request cap allows multipart overhead.
The server checks reported MIME, image signatures and JPEG/PNG metadata or WebP container metadata.
This is not a malware scan or complete decode of the image.

The Storage key is `{namespace}/barbers/{barberId}/{randomUuid}.{extension}`. Unique objects
prevent stale cached replacements. The profile saves the public link in the existing
`profile_photo_url` column; only the backend can write new links. Storage requests use the modern
server-only API key in the apikey header. Public reads need no secret.

The service locks the barber row while changing the link. A successful transaction triggers deletion
of the previous owned object; rollback triggers deletion of the new object. Cleanup is best effort:
if deletion fails after transaction completion, a warning identifies the orphaned object for
authorized operational cleanup. Never delete an object solely from an arbitrary legacy URL, and
never delete another environment's object. Preview teardown does not yet remove Storage objects;
an authorized maintainer should periodically remove closed preview prefixes that are no longer used.

For SHOP-08, reuse the image picker and the resource-agnostic Storage client/validation logic;
the catalog service needs its own authorization and persistence. The backend media classes currently
live in barbers-service because each service has its own standalone Docker build; extract a shared
library when implementing SHOP-08 rather than coupling the catalog API to barbers-service.

## Manual acceptance tests

Use a **local or dedicated PR preview** employee, not a real client's photo without permission.

- Add a barber and choose a valid image prior to save. Auth0 provisioning must complete only once.
  The image should appear when creation succeeds.
- Edit the barber, replace the image, save and refresh. Confirm a new object URL and the correct image.
- Edit unrelated details and confirm the image stays unchanged.
- Remove the photo and save. Confirm the employee remains ACTIVE and a placeholder with initials appears.
- Visit the public Barbers page (/barbers), homepage and customer booking barber cards.
  When a photo exists it should appear in all three, and its alt text should include the barber name.
- Switch to French and verify localized upload controls, errors and photo alternative text.
- Select a text file, an empty image, an image bigger than 2 MiB and a MIME-spoofed text file.
  Confirm invalid inputs are rejected; direct calls must also be rejected.
- Use customer and barber accounts or no token to check the write endpoints (403 and 401).
- Stop access to Storage or test with an unconfigured local stack. An employee save that succeeds
  before a photo call fails must not repeat account creation; the employee list displays a retry warning.
- In the Supabase dashboard, verify an upload exists under the intended namespace and that normal
  replacement and removal delete the old object.

## Automated tests

Backend (from backend/ with JDK 21):

```powershell
.\gradlew.bat :barbers-service:test :api-gateway:test
.\gradlew.bat spotlessCheck test jacocoTestReport jacocoTestCoverageVerification
```

Frontend (from frontend/):

```powershell
npm ci
npm run format
npm run format:check
npm run lint
npm run test:ci
npm run build
npx playwright test e2e/shop07.e2e.ts --project=desktop
npx playwright test e2e/shop07.e2e.ts --project=mobile
```

The backend tests use mocked HTTP Storage responses; the Playwright tests use the repository's
local mock-auth harness and mock the API. Real Supabase Storage and Auth0 integration require
the separate manual acceptance tests above.
