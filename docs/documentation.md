# Documentation guide

Back to [README](../README.md)

This page says where each kind of doc goes, how to write one, and lists every doc we have. Read it before you
add or move a doc, so `docs/` stays easy to find your way around.

> **Docs are part of the code.** A doc that is out of date is worse than no doc, because people trust it. If you
> change how something works, update its doc in the same PR. If you read a doc and it's wrong, fix it, even if
> it isn't yours. This page and [feature-principles.md](contributing/feature-principles.md) are live documents:
> they grow with the project, and every contributor keeps them current.

## Where docs live

| What | Where |
| --- | --- |
| What the project is, how to run it, architecture overview | [`README.md`](../README.md) (root) |
| How to work in the backend: layers, Flyway, gateway routes, Auth0 headers | [`backend/README.md`](../backend/README.md) |
| How to work in the frontend: translations, styles and shared components | [`frontend/I18N.md`](../frontend/I18N.md), [`frontend/STYLES.md`](../frontend/STYLES.md) |
| PR description and reviewers | [`.github/pull_request_template.md`](../.github/pull_request_template.md), [`.github/CODEOWNERS`](../.github/CODEOWNERS) |
| Everything else | `docs/`, in one of the folders below |

`backend/` and `frontend/` guides stay next to their code: they are for people working in that folder. Don't
copy them into `docs/`; link to them.

## The folders in `docs/`

| Folder | Put a doc here when it… | Examples |
| --- | --- | --- |
| `contributing/` | Is about **how the team works**: Git, PRs, reviews, rules every PR follows | `pull-requests.md`, `feature-principles.md` |
| `cross-cutting/` | Explains a rule or mechanism **every feature uses**, usually set up by one story (SEC, I18N, A11Y, AUTHZ) | `error-handling.md`, `form-validation.md` |
| `features/` | Explains **one feature or one API**: endpoints, behaviour, choices made | `services-page.md`, `shop-hours-api.md` |
| `architecture/` | Shows **how the parts fit**: C4 diagrams, domain model, data flows | `c4/shop02-container.md` |
| `operations/` | Is a **procedure** someone runs, or a **copy of settings** kept outside Git (Auth0, VM, backups) | `legacy-barber-account-linking.md`, `auth0/` |

Not sure? Ask yourself who reads it and when:

- Someone about to open **any** PR → `contributing/`
- Someone building **any** feature → `cross-cutting/` (and add its checklist to `feature-principles.md`)
- Someone working **on that feature** → `features/`
- Someone **running** something by hand → `operations/`

`documentation.md` is the only file directly in `docs/`. Every other doc goes in a folder.

## Rules

1. **One topic per doc.** If a doc covers two features, split it. If two docs cover the same thing, merge them and leave nothing behind.
2. **Name files after what they describe, not the ticket.** Lowercase, words separated by `-`: `shop-hours-api.md`, not `MCBH-30.md` or `ShopHours.md`. The story ID and Jira key go in the title instead: `# Shop hours API (SHOP-05 / MCBH-30)`. A feature outlives its ticket.
3. **Start with what the reader gets.** The title, then one or two sentences on what the doc covers (or the user story as a quote), then the details. Use the same plain style as the rest of the docs: short sentences, tables for lists of rules, code examples people can copy.
4. **Update the doc in the same PR as the code.** Reviewers can ask for it like they ask for tests. A new cross-cutting rule also needs its section in [feature-principles.md](contributing/feature-principles.md).
5. **Link with relative paths** (`../cross-cutting/error-handling.md`), so links work on GitHub and in the IDE. Link to the doc that owns a topic instead of copying its content.
6. **Moving or renaming a doc?** Search the whole repo for its old path before you push (code comments, `CODEOWNERS` and the PR template link to docs too), and update this page's index:
   ```bash
   git grep -n "old-name.md"
   ```
7. **A new folder** needs a reason: at least two docs that don't fit an existing folder. Add it to the table above in the same PR.
8. **No secrets or personal data** in docs: no keys, passwords, real user IDs or customer details. Use placeholders like `REPLACE_WITH_…`.
9. **Add every new doc to the index below.** If it isn't in the index, people won't find it.

## Doc template

```markdown
# <Topic> (<STORY-ID> / MCBH-<id>)

Back to [Documentation guide](../documentation.md)

> *As a <user>, I want <goal> so that <reason>.*   ← optional: the user story

<One or two sentences: what this doc covers and who it's for.>

## <How it works / API / Rules>

## Known limits      ← optional: what's accepted for now, and the follow-up

## Where things are  ← optional: table of files and folders
```

## Index

Keep this list sorted by folder, one line per doc.

**Contributing**
- [Git and pull request guidelines](contributing/pull-requests.md): branches, commits, PRs, reviews, merging, CI checks.
- [Feature principles](contributing/feature-principles.md): the checklist every code PR follows (live document).

**Cross-cutting**
- [Error handling (SEC-02)](cross-cutting/error-handling.md): error body, request IDs, toasts and error pages, the 4 rules.
- [Form validation and input cleaning (SEC-01)](cross-cutting/form-validation.md): `<app-form-input>`, shared validators, server-side rules, XSS and SQL injection.
- [Keyboard-only access (A11Y-01)](cross-cutting/keyboard-access.md): skip link, `appDialogFocus` for overlays, keeping focus when part of the page changes, how to test.
- [Mobile layout and navigation (A11Y-04)](cross-cutting/mobile-layout.md): mobile menu, responsive layouts, touch targets, tables and phone keyboards.

**Features**
- [Services page (CUST-01)](features/services-page.md): public services page, catalog API, badges and prices.
- [Booking an appointment (CUST-03 / CUST-04a)](features/booking.md): the one-page booking at `/customer/book`, the confirmation page, free times and the price snapshot.
- [Confirmation invoice (BILL-01)](features/confirmation-invoice.md): the invoice created at booking, its PDF, the Resend email and local setup.
- [Resending an invoice (BILL-03)](features/invoice-resend.md): the admin invoices page, the search and what a resend changes.
- [Shop hours API (SHOP-05)](features/shop-hours-api.md): weekly hours and closed dates.
- [Employee management (SHOP-06)](features/employee-management-api.md): editing and deactivating employees.
- [SHOP-02 service communication](features/shop02-integration.md): creating barber accounts across barbers-service, customers-service and Auth0.
- [Reward settings (REWARD-02)](features/reward-settings-api.md): how points are earned, and adding, turning off or removing rewards.

**Architecture**
- [C4 L2: SHOP-02 container view](architecture/c4/shop02-container.md)
- [C4 L2: BARB-02 container view](architecture/c4/barb02-container.md)
- [C4 L2: BILL-01 container view](architecture/c4/bill01-container.md)

**Operations**
- [Link an existing barber account](operations/legacy-barber-account-linking.md): operator procedure for legacy or seeded barbers.
- [Demo data and test accounts (DEV-05)](operations/demo-data.md): load or reset the Sprint Review demo data, and set up the customer, barber and admin test accounts.
- [Auth0 Post-Login Action](operations/auth0/post-login-action.js) and [email templates](operations/auth0/email-templates): copies of the tenant's code and templates (see the README's Auth0 section).
