# Mobile layout and navigation (A11Y-04)

MCBH-68 establishes the base mobile layout for every feature. Booking-specific interaction requirements are tracked separately in A11Y-05 (MCBH-69).

## Rules

- Pages fit widths from 360 to 430 CSS px without horizontal scrolling on the document. Use flexible grids (`minmax(0, 1fr)`), wrapping flex rows and the shared spacing tokens. Do not hide document overflow to mask a layout problem.
- The shared header collapses the primary navigation and account actions at 48rem. The icon-only Menu button, brand and language switch stay in one row. The native Menu button has a translated accessible name and exposes `aria-expanded` and `aria-controls`; closed links and actions are not keyboard stops. Escape closes the menu and restores focus. Tapping outside or navigating also closes it. Role-based links and account actions are preserved.
- Use `--touch-target` (44px) and shared buttons/form fields. On narrow screens, buttons, links, text inputs, selects, summaries and radio/checkbox labels have a minimum target height. The checkbox/radio graphic can remain smaller when its surrounding label is the target.
- Wide admin tables use the shared `.table-scroll` container; only the table scrolls horizontally. A stacked card layout is also acceptable. Keep table headings and row actions available. Use `overflow-wrap: break-word` instead of reducing headings to mid-word fragments to fit.
- Use `app-form-input` with `type="email"`, `type="tel"` or `type="number"`. Use `inputmode="numeric"` for whole numbers and `inputmode="decimal"` for fractional amounts. Do not change validation or stored values just to select a keyboard.
- Keep all new labels in EN and FR. Preserve [keyboard access](keyboard-access.md), focus rings and native dialog behavior.

## Verify

From `frontend/`, run `npm run test:ci` and `npx playwright test e2e/mobile-layout.e2e.ts --project=mobile`. The browser suite uses mocked responses and checks populated pages, tables, dialogs, the menu and touch target heights at 360, 390 and 430 CSS px in both languages.

For acceptance, use the running app with real demo accounts. In Chrome DevTools device mode, check an iPhone (e.g. 390 × 844) and an Android phone (e.g. 360 × 800), plus the 430px upper boundary. Verify public/auth pages and each role's dashboard and pages. Open admin settings sections, service and barber forms, rewards dialogs, and barber time off. Swipe wide tables, confirm the rest of the page does not scroll sideways, and check the menu, language switch and touch targets. Attach before/after screenshots to the PR. Device emulation does not show a real OS keyboard; check native input types/inputmode in Elements and, if possible, on a phone.
