# Keyboard-only access (A11Y-01)

Back to [README](../../README.md) · [Documentation guide](../documentation.md) · [Feature principles](../contributing/feature-principles.md#a11y-01-keyboard-only-use)

Story: MCBH-31. Someone who can't use a mouse can do everything in the app with Tab, Shift+Tab, Enter,
Space, the arrow keys and Esc. This page explains what is already built in and what a new feature has to do.

## What is already in place

| Piece | Where | What it does |
| --- | --- | --- |
| Focus ring | `:focus-visible` in `frontend/src/styles.css` | 2 px ring on everything you can tab to. Set `--focus-ring` on dark containers ([STYLES.md, Focus](../../frontend/STYLES.md#focus)). |
| Skip to content | `frontend/src/app/app.html` | First thing Tab reaches on every page. Moves focus to `<main id="main-content">`, past the header. Label: `a11y.skipToContent`. |
| `appDialogFocus` | `frontend/src/app/shared/directives/dialog-focus.ts` | On an overlay: Tab and Shift+Tab stay inside it, and when it closes, focus goes back to the button that opened it. |
| Native `<dialog>` | employee Add / Edit / Deactivate | `showModal()` keeps focus inside, closes with Esc and gives focus back on its own. |

## Rules for a new feature

1. **Use real elements.** Something you click is a `<button>` (an action) or an `<a routerLink>` (goes to a page).
   Never `(click)` on a `<div>`, `<span>`, `<li>` or `<img>`: Tab can't reach it and Enter does nothing.
2. **Keep the DOM order the reading order.** Don't reorder with CSS (`order`, `flex-direction: row-reverse`,
   absolute positioning) in a way that makes Tab jump around, and never use `tabindex` above 0.
3. **Hiding a native control?** Keep it focusable (`.visually-hidden` or `opacity: 0`, never `display: none`),
   and show the ring on what the user sees, for example `.choice:has(input:focus-visible)` or
   `.file-input:focus-visible + .upload-button`.
4. **Overlays.** Prefer a native `<dialog>` opened with `showModal()`. If you build one from a `<div>`:
   - put `appDialogFocus` on the element with `role="dialog"` (or `alertdialog`) and `aria-modal="true"`;
   - close it with `(keydown.escape)` on that same element;
   - move focus into it when it opens (its first field, or Cancel for a confirmation), with `afterNextRender`;
   - render it with `@if`, so closing it destroys the directive and focus goes back to the opener.
5. **Don't lose focus when part of the page is replaced.** If the button the user just pressed disappears
   (a step changes, a row is removed, a form is replaced by a message), move focus to what comes next. The
   booking page does this: Continue focuses the date field, Change barber focuses the chosen barber.
6. **Custom widgets** (tabs, menus, carousels) follow the
   [WAI-ARIA patterns](https://www.w3.org/WAI/ARIA/apg/patterns/). The services page tabs (arrow keys between
   tabs) are an example.

## How to test your PR

Unplug the mouse (or don't touch it) and, from the top of each page you changed:

1. Press Tab once: "Skip to content" appears. Press Enter: the next Tab lands in the page, not the header.
2. Tab through everything. Every link, button and field is reached, in an order that makes sense, and you
   always see the ring.
3. Use every control: Enter on links and buttons, Space on checkboxes, arrow keys in radio groups,
   `<select>` and date fields.
4. Open every overlay: Tab can't leave it, Esc closes it, and focus is back on the button that opened it.
5. Do the main task of the page from start to end (for `/book`: service, barber, date, time, confirm).

`frontend/e2e/keyboard.e2e.ts` checks the skip link, the Edit service overlay and the `/book` focus moves
with the keyboard only. Add a test there when your feature has an overlay or a step that replaces the
button the user pressed.

Write what you checked in the PR's Accessibility checklist. Lighthouse doesn't test any of this, so a good
Lighthouse score isn't enough on its own.

## Known limits

- The Auth0 pages (Universal Login) aren't ours; we can't change their keyboard behaviour.
- After a route change, focus stays on the link that was pressed (the header and admin menu stay on screen).
  Moving it to the new page's heading would help screen reader users; it isn't done yet.
- The phone menu button is part of A11Y-04 (MCBH-68). It must follow the rules above.
