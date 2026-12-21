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

## Checklist
- [ ] PR title follows `feat(MCBH-<id>): short description`
- [ ] My change follows every principle in `docs/contributing/feature-principles.md` that applies to it
- [ ] My branch is up to date with `main`, and CI is green
- [ ] I added or updated tests, and they pass locally (`npm test` / `./gradlew test`)
- [ ] All new UI text is in both `en.json` and `fr.json` (see `frontend/I18N.md`)
- [ ] Dates and prices use `localDate` / `localCurrency`
- [ ] No secrets, `.env` files, `node_modules/` or build output committed

## Dev notes (optional)
Technical details reviewers should know.

## Linked pull requests (optional)
