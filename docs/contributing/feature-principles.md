# Feature principles

Back to [README](../../README.md) · [Documentation guide](../documentation.md) · [Git and PR guidelines](pull-requests.md)

Some rules are not one ticket's job: every feature has to respect them. Each one was set up by a story
(SEC-01, SEC-02, I18N-01…), and from then on **every code PR** follows it. This page lists them in one place,
so you can check your PR against all of them before asking for a review.

> **This is a live document.** It grows every time the team defines a new rule. When you merge a story that
> sets up a principle (for example A11Y-01), adding its section here is part of that story's done. Found a
> gap, a rule nobody wrote down, or a check that doesn't work anymore? Fix it in your PR, or tell the team.
> A rule that only lives in someone's head gets broken by the next PR.

## How to use this page

1. Before you open a PR that changes code, go through the **Principles in place** below.
2. Each principle has a short checklist and a link to its full guide. You don't need to re-read the guide every
   time, only when the checklist item isn't obvious for your change.
3. A principle that doesn't apply to your change (a backend-only PR and translations, for example) is fine to
   skip. Say so in the PR description if a reviewer might wonder.
4. Reviewers check the same list. "It's in feature-principles.md" is a valid review comment.

| ID | Principle | Status | Full guide |
| --- | --- | --- | --- |
| [SEC-01](#sec-01-input-validation) | Input validation | In place | [form-validation.md](../cross-cutting/form-validation.md) |
| [SEC-02](#sec-02-error-handling) | Error handling | In place | [error-handling.md](../cross-cutting/error-handling.md) |
| [I18N-01](#i18n-01-english-and-french) | English and French | In place | [frontend/I18N.md](../../frontend/I18N.md) |
| [AUTHZ-01/02](#authz-0102-access-rules) | Access rules | In place | [backend/README.md, Access rules](../../backend/README.md#access-rules-mcbh-27) |
| [A11Y-01](#a11y-01-keyboard-only-use) | Keyboard-only use | In place | [keyboard-access.md](../cross-cutting/keyboard-access.md) |
| [A11Y-04](#a11y-04-mobile-layout-and-navigation) | Mobile layout and navigation | In place | [mobile-layout.md](../cross-cutting/mobile-layout.md) |
| [A11Y](#a11y-accessibility) | Accessibility (other stories) | Partly defined | [frontend/STYLES.md](../../frontend/STYLES.md) (focus, form fields) |
| [Planned](#planned-principles) | Audit log, personal data, security headers, mobile… | Not defined yet | |

---

## Principles in place

### SEC-01: Input validation

Story: MCBH-20. Every value a user can send is checked on both sides, and text is cleaned before it's saved.

- [ ] Every form field has its rule on the `FormControl` (`AppValidators.*`, `Validators.maxLength`), and uses `<app-form-input>`.
- [ ] Every request DTO has `@Valid` in the controller, and the **same** rules as the form, with message keys.
- [ ] `@Size` matches the database column, so a long value is a 422, not a 500.
- [ ] Changed a pattern in `ValidationPatterns.java`? Change `app-validators.ts` in the same PR (and the reverse).
- [ ] No SQL or JPQL built by joining strings. User-chosen sort columns go through a fixed list.
- [ ] No `[innerHTML]` or `bypassSecurityTrust…()` with user text. A `@RawInput` field has its own strict rule.
- [ ] A new custom constraint annotation (like `@ValidPhoneNumber`) has its path in the `unused` exclude list of `backend/qodana.yaml`. Qodana reports its `message()`, `groups()` and `payload()` as unused because the validator calls them by reflection.

### SEC-02: Error handling

Story: MCBH-21. When something fails, the user knows what happened and what to do, and nothing is lost.

- [ ] Errors are thrown as `NotFoundException`, `InvalidInputException` or `ConflictException` with a message key that says what to do next, in **both** `messages.properties` and `messages_fr.properties`.
- [ ] A form doesn't reset or navigate away when a save fails. Its calls, and background calls that aren't the page's main data, use `silentErrors()`.
- [ ] An action that writes more than one row or table is one `@Transactional` method. Calls to Auth0, Resend or another service stay outside it and have a timeout.
- [ ] No personal data (names, emails, phone numbers, form contents) in logs or in exception messages. Log IDs.

### I18N-01: English and French

Story: MCBH-14. Every piece of text a user can see exists in English and French.

- [ ] No hard-coded text in templates, attributes (`aria-label`, `placeholder`, `alt`, `title`) or TypeScript toasts.
- [ ] Every new key is in both `en.json` and `fr.json`. Backend messages are in both `.properties` files.
- [ ] A new service's `messages_fr.properties` is in the `SpellCheckingInspection` exclude list of `backend/qodana.yaml`, so Qodana doesn't read French as typos.
- [ ] Dates and prices use `localDate` / `localCurrency`.
- [ ] You switched to FR and checked every screen you touched, including errors and empty states. Screenshots in both languages are in the PR for UI changes.

### AUTHZ-01/02: Access rules

Stories: MCBH-17 (pages) and MCBH-27 (data). Users only see the pages and the data their role allows.

- [ ] A new page has its role in `PAGE_ACCESS` (`frontend/src/app/core/auth/authorization.config.ts`), the one place the frontend role rules live.
- [ ] A new API path has its route in the gateway and its role rule in `SecurityConfig.java`. Without a rule, the gateway refuses it.
- [ ] The service takes the user from the token (`/me`, `AuthenticatedUser`), never from an ID in the URL or the body. Changing an ID can't show or change another user's data, and a test proves it.
- [ ] A public endpoint never returns contact or commission data.

### A11Y-01: Keyboard-only use

Story: MCBH-31. Everything in the app works with the keyboard alone.

- [ ] Every clickable thing is a `<button>` or an `<a>`. No `(click)` on a `<div>`, `<span>`, `<li>` or `<img>`, and no `tabindex` above 0.
- [ ] Tab from "Skip to content" to the footer: the order follows the page, and you always see the focus ring (also on a hidden native input).
- [ ] An overlay is a native `<dialog>` with `showModal()`, or a `<div role="dialog">` with `appDialogFocus` and `(keydown.escape)`. Tab can't leave it, Esc closes it, and focus goes back to the button that opened it.
- [ ] When the button you pressed disappears (a step changes, a row is removed), focus moves to what comes next instead of back to the top of the page.
- [ ] You did the page's main task with the keyboard only, and wrote what you checked in the PR.

### A11Y-04: Mobile layout and navigation

- [ ] Pages fit 360–430 CSS pixels without page-level horizontal scrolling. Wide tables scroll within their own container.
- [ ] Touch targets are at least 44 px tall; use native inputs with the correct type/inputmode and shared controls.
- [ ] Check changed screens and the mobile menu at iPhone and Android sizes in Chrome DevTools, in both languages. Attach screenshots to UI PRs.

See [mobile-layout.md](../cross-cutting/mobile-layout.md) for examples and testing.

### A11Y: Accessibility

Epic: MCBH-11 (target: WCAG 2.1 AA). Only part of this is defined yet; the stories below will add to it.
Until then, every UI PR checks:

- [ ] **Lighthouse:** run Chrome DevTools > Lighthouse > **Accessibility** on every page you added or changed. Fix every issue your change added. Main pages must score at least 90 (the bar from A11Y-03a, MCBH-44). Write the score in the PR template's Accessibility checklist.
- [ ] **Keyboard:** follow [A11Y-01](#a11y-01-keyboard-only-use) above. Never `outline: none` (see [STYLES.md, Focus](../../frontend/STYLES.md#focus)).
- [ ] **Forms:** fields use `<app-form-input>` or `<app-form-field>`, so the label, `aria-invalid` and `aria-describedby` are already right.
- [ ] Decorative icons have `aria-hidden="true"`; meaningful images and icon-only buttons have translated alternative text.

To be added here when each story is merged (owner: the story's assignee):

| Story | Jira | Adds the rule for |
| --- | --- | --- |
| A11Y-02 | MCBH-43 | Screen readers: labels, heading order, messages read out, page language |
| A11Y-03a | MCBH-44 | Contrast 4.5:1, never colour alone, 200% zoom |
| A11Y-03b | MCBH-75 | Larger text and high-contrast theme: every page still works with them on |
| A11Y-05 | MCBH-69 | Mobile booking flow, confirmation, time slots and errors |

---

## Planned principles

These stories will add a rule for every feature once they're done. The owner adds the section above, with its
checklist, in the same PR (or right after).

| Story | Jira | Will add a rule for |
| --- | --- | --- |
| SEC-03 | MCBH-45 | Writing an audit log entry when a feature changes prices, appointments, receipts, employees or rewards |
| SEC-05a / SEC-05b | MCBH-57 / MCBH-76 | Personal data: what a new table must include in the download, and remove or anonymize on account deletion |
| SEC-06 | MCBH-86 | Security headers, CORS origins, dependency scanning |
| AUTH-03 | MCBH-46 | Session timeout behaviour on new pages |

---

## Adding or changing a principle

Do it in a PR like any other change (a `doc/` branch, or inside the story's own PR). Keep each principle short:

```markdown
### <STORY-ID>: <Principle name>

Story: MCBH-<id>. <One sentence: what users get from it.>

- [ ] <Something a contributor can check in their own PR, in one line>
- [ ] <…3 to 6 items. Put the details and examples in the full guide, not here>
```

Then:

1. Add or update its row in the table at the top, and remove it from **Planned principles** or the A11Y table.
2. Put the full explanation (why, examples, known limits) in a guide in `docs/cross-cutting/` (see the [documentation guide](../documentation.md)), and link it.
3. If every PR author should tick it, add it to the **Feature principles** section of `.github/pull_request_template.md` (one short group, 2 or 3 lines).
4. Tell the team in the channel. A new rule applies to PRs opened after it's merged; nobody has to redo merged work, but fix it when you're already in that code.

Rules change. If a checklist item is wrong, outdated or too strict, change it here in a PR instead of ignoring
it. Every item on this page should be something we actually do.
