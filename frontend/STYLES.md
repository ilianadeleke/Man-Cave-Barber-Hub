# Styles and shared components

Every page uses the same colors, text sizes, spacing and building blocks, taken from the Figma file
([MCBH – Main Screens](https://www.figma.com/design/GdGcgdJJxjvSMAF6659GqB/MCBH-%E2%80%93-Main-Screens?node-id=1-4),
pages **Foundations** and **Components**). They live in two places:

| What                                                                                                   | Where                                 |
| ------------------------------------------------------------------------------------------------------ | ------------------------------------- |
| Design tokens (colors, spacing, radius, shadow, text sizes), text classes, buttons, inputs, focus ring | `frontend/src/styles.css`             |
| Card, Section heading, Form field, Empty state, Loading state, System page                             | `frontend/src/app/shared/components/` |

---

## The 5 rules

1. **No hex colors or pixel values in component CSS.** Not `color: #55524d`, but `color: var(--text-secondary)`. Not `padding: 16px`, but `padding: var(--space-16)`.
2. **Use a shared component before writing your own.** A page title is `<app-section-heading>`, a white box is `<app-card>`, a list that is loading is `<app-loading-state>`, a list with nothing in it is `<app-empty-state>`, a labelled input is `<app-form-field>`.
3. **Never remove the focus outline.** No `outline: none`. The global `:focus-visible` rule gives every link and button a visible ring for keyboard users.
4. **Shared components receive text already translated.** Write `[title]="'admin.services.title' | translate"`, never a hard-coded string (see [I18N.md](I18N.md)).
5. **A value is missing from the tokens?** Check Figma first. If the designer uses it, add it to `:root` in `styles.css` (Figma name with `/` turned into `-`) in your PR, and say so in the PR description. Don't invent a one-off value in a component.

---

## Design tokens

Use them with `var(--name)` in any CSS file.

### Colors

| Token                  | Value                                 | Use it for                                      |
| ---------------------- | ------------------------------------- | ----------------------------------------------- |
| `--bg-header`          | `#111110`                             | Header and footer background                    |
| `--bg-surface`         | `#ffffff`                             | Cards, inputs, dialogs                          |
| `--bg-muted`           | `#e8e5de`                             | Disabled buttons and inputs, skeleton bars      |
| `--bg-page`            | `#f5f3ef`                             | Page background behind cards, system pages      |
| `--text-primary`       | `#111110`                             | Normal text                                     |
| `--text-secondary`     | `#57544e`                             | Subtitles, descriptions, hints, placeholders    |
| `--text-on-dark`       | `#ffffff`                             | Text on the header, footer or a dark background |
| `--brand-accent`       | `#b28c5a`                             | Primary buttons, active links, highlights       |
| `--brand-accent-hover` | from Figma _Button / Primary / Hover_ | Primary button on hover                         |
| `--border-default`     | `#e8e5de`                             | Borders of cards, inputs, tables                |
| `--status-success`     | `#2f7a4a`                             | Success messages and badges                     |
| `--status-error`       | `#c0392b`                             | Error messages, invalid inputs                  |
| `--status-warning`     | `#ed8f03`                             | Warnings                                        |
| `--focus-ring`         | `#111110`                             | Keyboard focus outline (see [Focus](#focus))    |
| `--surface-on-dark`    | white at 6 %                          | Cards on a dark section (home page barbers)     |
| `--border-on-dark`     | white at 12 %                         | Borders of cards on a dark section              |
| `--overlay-image`      | `--bg-header` at 65 %                 | Darkens a background photo under white text     |

### Spacing, radius, shadow

| Token                                                                                          | Value                                             |
| ---------------------------------------------------------------------------------------------- | ------------------------------------------------- |
| `--space-4`, `--space-8`, `--space-12`, `--space-16`, `--space-24`, `--space-32`, `--space-48` | 4 to 48 px                                        |
| `--radius-sm`                                                                                  | 6 px (inputs)                                     |
| `--radius-md`                                                                                  | 10 px (buttons, service cards)                    |
| `--radius-lg`                                                                                  | 20 px (cards, empty state, badges)                |
| `--shadow-card`                                                                                | The Figma "Elevation/Card" shadow                 |
| `--layout-max-width`                                                                           | 1280 px, the content width of a home page section |

### Text

Use the class in HTML. The tokens (`--font-size-h1`, `--line-height-h1`, …) are there if you need them in CSS.

| Class            | Figma style | Size / line height | Weight   |
| ---------------- | ----------- | ------------------ | -------- |
| `text-display`   | Display     | 48 / 48            | Bold     |
| `text-h1`        | H1          | 32 / 40            | Bold     |
| `text-h2`        | H2          | 24 / 32            | SemiBold |
| `text-h3`        | H3          | 20 / 28            | SemiBold |
| (default body)   | Body        | 16 / 1.5           | Regular  |
| `text-small`     | Small       | 14 / 1.5           | Regular  |
| `text-label`     | Label       | 12 / 16            | Medium   |
| `text-secondary` |             | color only         |          |

The class sets the **look**, the tag sets the **meaning**. Each page has exactly one `<h1>`, then `<h2>`, `<h3>` in order. A section title that should look small is still an `<h2>`, with `class="text-h3"` if needed.

```html
<h2 class="text-h3">Opening hours</h2>
<p class="text-small text-secondary">Closed on Mondays.</p>
```

`visually-hidden` hides text on screen but keeps it for screen readers (for example a label for an icon-only button).

---

## Buttons

```html
<button type="button" class="btn btn-primary">Book now</button>
<button type="button" class="btn btn-secondary">Cancel</button>
<button type="button" class="btn btn-primary" [disabled]="saving()">Save</button>
<a class="btn btn-secondary" routerLink="/login">Log in</a>
```

| Class                | Look                                             |
| -------------------- | ------------------------------------------------ |
| `btn btn-primary`    | Gold. One per screen or section: the main action |
| `btn btn-secondary`  | White with gold border. Other actions            |
| `disabled` attribute | Grey, no hover, not clickable                    |

Hover and focus are already handled. Use `<button>` for actions and `<a>` for navigation, both can have the `btn` classes.

---

## Shared components

Each one is standalone: add it to your component's `imports: [ … ]`.

```ts
import { Card } from '../../../shared/components/card/card';
import { EmptyState } from '../../../shared/components/empty-state/empty-state';
import { FormField } from '../../../shared/components/form-field/form-field';
import { LoadingState } from '../../../shared/components/loading-state/loading-state';
import { SectionHeading } from '../../../shared/components/section-heading/section-heading';
```

### Section heading: `<app-section-heading>`

The title row at the top of a page or section: title, optional subtitle, optional buttons on the right.

| Input      | Type           | Default      |                                                                           |
| ---------- | -------------- | ------------ | ------------------------------------------------------------------------- |
| `title`    | string         | **required** | Already translated                                                        |
| `subtitle` | string or null | `null`       | Hidden when null                                                          |
| `level`    | `1` or `2`     | `1`          | `1` renders an `<h1>` (page title), `2` an `<h2>` (section inside a page) |

Buttons go in the `actions` slot: add the `actions` attribute to them.

```html
<app-section-heading
  [title]="'admin.services.title' | translate"
  [subtitle]="'admin.services.countOther' | translate: { count: services().length }"
>
  <button actions type="button" class="btn btn-primary" (click)="openAdd()">
    {{ 'admin.services.add' | translate }}
  </button>
</app-section-heading>
```

### Card: `<app-card>`

A white box with border, large radius and shadow. Put anything inside.

| Input     | Values                                   | Default |
| --------- | ---------------------------------------- | ------- |
| `padding` | `'none'`, `'md'` (16 px), `'lg'` (24 px) | `'lg'`  |

Use `padding="none"` for a table that should touch the edges. The card clips its content to its rounded corners, so wrap a wide table in a scrolling div:

```html
<app-card padding="none">
  <div class="table-scroll">
    <!-- .table-scroll { overflow-x: auto; } in your page CSS -->
    <table>
      …
    </table>
  </div>
</app-card>
```

### Form field: `<app-form-field>` + `class="input"`

Adds the label, an optional hint and the error message around **your** input. The input stays in your template so your form bindings work as usual.

| Input     | Type           | Default      |                                   |
| --------- | -------------- | ------------ | --------------------------------- |
| `label`   | string         | **required** | Already translated                |
| `fieldId` | string         | **required** | Must equal the `id` of your input |
| `error`   | string or null | `null`       | Shown in red under the input      |
| `hint`    | string or null | `null`       | Shown in grey under the input     |

Give the input `class="input"`, and link it to the error for screen readers. The error's id is always `<fieldId>-error`.

```html
<app-form-field
  fieldId="service-name"
  [label]="'admin.services.form.name' | translate"
  [error]="nameError()"
>
  <input
    id="service-name"
    class="input"
    formControlName="name"
    [attr.aria-invalid]="nameError() ? true : null"
    [attr.aria-describedby]="nameError() ? 'service-name-error' : null"
  />
</app-form-field>
```

`aria-invalid="true"` also turns the border red, so the look and the accessibility come from the same attribute. `class="input"` works on `<input>`, `<select>` and `<textarea>`.

### Loading state: `<app-loading-state>`

Grey skeleton cards that pulse while data loads. Screen readers hear the label instead.

| Input   | Type   | Default      |                                                             |
| ------- | ------ | ------------ | ----------------------------------------------------------- |
| `label` | string | **required** | Already translated, usually `'common.loading' \| translate` |
| `count` | number | `3`          | How many skeleton cards                                     |

### Empty state: `<app-empty-state>`

A card with an icon, a title, an optional sentence and an optional button, for a list with nothing in it.

| Input     | Type           | Default      |
| --------- | -------------- | ------------ |
| `title`   | string         | **required** |
| `message` | string or null | `null`       |

Anything between the tags (usually one primary button) is shown at the bottom.

### System page: `<app-system-page>`

The centered layout of the error and system pages (404, 500, offline, session expired, 403): icon, optional status code, title, message and buttons. The pages themselves are in `features/system/`; you normally don't need a new one.

| Input     | Type                                                 | Default      |
| --------- | ---------------------------------------------------- | ------------ |
| `icon`    | `'search'`, `'alert'`, `'wifi'`, `'clock'`, `'lock'` | **required** |
| `tone`    | `'accent'`, `'error'`, `'warning'`                   | `'accent'`   |
| `code`    | string or null                                       | `null`       |
| `title`   | string                                               | **required** |
| `message` | string                                               | **required** |

Buttons go in the `actions` slot. Anything else between the tags is shown under the buttons.

### Loading, error, empty, list: the usual pattern

```html
@if (loading()) {
<app-loading-state [label]="'common.loading' | translate" />
} @else if (loadError(); as errorKey) {
<p class="form-error" role="alert">{{ errorKey | translate }}</p>
} @else if (items().length === 0) {
<app-empty-state
  [title]="'myFeature.empty' | translate"
  [message]="'myFeature.emptyHint' | translate"
>
  <button type="button" class="btn btn-primary" (click)="openAdd()">
    {{ 'myFeature.add' | translate }}
  </button>
</app-empty-state>
} @else {
<app-card padding="none">…</app-card>
}
```

A full example is `features/admin/manage-services-page/manage-services-page.html`.

---

## Focus

Every element you can reach with Tab shows a 2 px ring (`:focus-visible` in `styles.css`). It is dark by default. On a dark background, set the ring to white on the container:

```css
.my-dark-banner {
  background: var(--bg-header);
  --focus-ring: var(--text-on-dark);
}
```

The header and footer already do this. Test your page by pressing Tab from the top: you must always see where you are.

---

## Testing a component that has required inputs

`title`, `label` and `fieldId` are `input.required()`. A test that renders the component without them fails with **NG0950: Input "title" is required but no value is available yet**. Set them before the first `whenStable()`:

```ts
fixture = TestBed.createComponent(SectionHeading);
fixture.componentRef.setInput('title', 'Services');
await fixture.whenStable();
```

To test `<app-form-field>` or anything else with projected content, declare a small host component in the spec (see `form-field.spec.ts`).

---

## Switch

An on/off toggle is a checkbox with `class="switch"` and `role="switch"`, inside its `<label>`.

```html
<label><input type="checkbox" role="switch" class="switch" [checked]="on()" /> Full day</label>
```

## Checklist before opening a UI pull request

- [ ] No hex color, `px` spacing or `font-size` in my component CSS that a token already covers
- [ ] Page title is `<app-section-heading>` (one `<h1>` per page)
- [ ] Lists use `<app-loading-state>` and `<app-empty-state>`
- [ ] Inputs use `<app-form-field>` + `class="input"`, with `aria-invalid` and `aria-describedby` when there is an error
- [ ] Buttons use `btn btn-primary` / `btn btn-secondary`, one primary per section
- [ ] I pressed Tab through the page and always saw the focus ring
- [ ] Compared with the Figma screen at 1440 px wide
