<!-- PR title format: feat(MCBH-<id>): short description in lowercase -->

**JIRA:** https://<your-site>.atlassian.net/browse/MCBH-

## Context
What is the ticket about, and why are we making this change?

## Changes
What changed, and which parts of the app (frontend / which service / database) it affects. Bullets are fine.

## How to test
Steps a reviewer can follow to check it works (pages to open, buttons to click, API calls to make).

## Before and After UI (required for UI changes)
Screenshots in **English and French**. For a new screen, screenshots of what it looks like.

## Architecture
- [ ] No new communication between services, **or** I updated the C4 L2 diagram in `docs/architecture/c4`
- [ ] No database change, **or** I added a new Flyway migration (I did not edit an old one)
- [ ] No new API path, **or** I added its route in the gateway and its role rule in `SecurityConfig.java`

## Feature principles
Check each item, or write **N/A** after it if your change doesn't touch that area. Details and the full list are in `docs/contributing/feature-principles.md`.

**Accessibility (A11Y)**
- [ ] I ran Lighthouse (Accessibility) on every page I added or changed, with no new issues. Score: ___ (90 or more)
- [ ] I pressed Tab through those pages: I can reach every link, button and field, and I always see the focus ring
- [ ] Overlays I added close with Esc, keep Tab inside, and give focus back to the button that opened them ([keyboard-access.md](../docs/cross-cutting/keyboard-access.md))
- [ ] Changed screens fit 360–430 px, have 44 px tap targets and appropriate phone keyboards; I checked iPhone and Android sizes in both languages ([mobile-layout.md](../docs/cross-cutting/mobile-layout.md))
- [ ] Icon-only buttons and meaningful images have translated alternative text; decorative icons have `aria-hidden="true"`

**Localization (I18N-01)**
- [ ] All new UI text is in both `en.json` and `fr.json` (see `frontend/I18N.md`), and new backend messages are in both `messages*.properties` files
- [ ] Dates and prices use `localDate` / `localCurrency`
- [ ] A new service's `messages_fr.properties` is in the `SpellCheckingInspection` exclude list of `backend/qodana.yaml`
- [ ] I switched to FR and checked every screen I touched, including errors and empty states

**Forms and input (SEC-01)**
- [ ] Fields use the shared `<app-form-input>` and `AppValidators` rules, not a custom input or a one-off validator (see `docs/cross-cutting/form-validation.md`)
- [ ] The request DTO has `@Valid` and the same rules as the form
- [ ] A new custom constraint annotation is in the `unused` exclude list of `backend/qodana.yaml`
- [ ] No SQL or JPQL built by joining strings, and no `[innerHTML]` or `bypassSecurityTrust…()` with user text

**Error handling (SEC-02)**
- [ ] Errors are thrown as `NotFoundException` / `InvalidInputException` / `ConflictException` with a message key that says what to do next
- [ ] A failed save keeps what the user typed: form and background calls use `silentErrors()`, field errors use `applyApiFieldErrors()`
- [ ] An action that writes more than one row or table is one `@Transactional` method; calls to Auth0, Resend or other services stay outside it and have a timeout
- [ ] No personal data (names, emails, phone numbers, form contents) in logs or exception messages

**Access rules (AUTHZ-01/02)**
- [ ] A new page has its role in `PAGE_ACCESS` (`authorization.config.ts`)
- [ ] The service takes the user from the token, never from an ID in the URL or body, and a test proves another user's data can't be reached
- [ ] A public endpoint returns no contact or commission data

## Checklist
- [ ] PR title follows `feat(MCBH-<id>): short description`
- [ ] My change follows any principle in `docs/contributing/feature-principles.md` that isn't listed above yet
- [ ] My branch is up to date with `main`, and CI is green
- [ ] I added or updated tests, and they pass locally (`npm test` / `./gradlew test`)
- [ ] No secrets, `.env` files, `node_modules/` or build output committed

## Dev notes (optional)
Technical details reviewers should know.

## Linked pull requests (optional)
