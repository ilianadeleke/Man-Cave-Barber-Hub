# Form validation and input cleaning (SEC-01)

Every rule is checked **twice**: in the Angular form, so the user sees the problem right away, and again in the service, so a request that skips the form (Postman, curl, a modified page) is refused the same way. On top of that, every service **cleans the text** it receives before checking it. 


```
 <app-form-input>         JSON          InputSanitizer          @Valid            JPA
 "*" + red error  ───────────────▶  remove HTML, trim  ───▶  same rules  ───▶  bound parameters
 under the field                     (every string)          422 + fieldErrors   (no SQL injection)
        ▲                                                         │
        └──────────── applyApiFieldErrors() puts them under the fields ┘
```

## 1. Frontend: `<app-form-input>`

`shared/components/form-input/` is one input with its label and its error message. Use it for every field that takes typed characters: `text`, `email`, `password`, `number`, `tel`, `url`, `search`, `date`, `time`, `datetime-local`, `month` and `textarea` for several lines.

```ts
import { FormInput } from '../../../shared/components/form-input/form-input';
import { AppValidators } from '../../../core/validation/app-validators';

@Component({ imports: [ReactiveFormsModule, TranslatePipe, FormInput], ... })
export class BookingForm {
  readonly form = this.fb.group({
    name: ['', [AppValidators.notBlank, Validators.maxLength(80)]],
    email: ['', [AppValidators.notBlank, AppValidators.email]],
    phone: ['', [AppValidators.notBlank, AppValidators.phone]],
    price: [null as number | null, [Validators.required, AppValidators.price]],
    date: ['', [Validators.required, AppValidators.date({ notPast: true })]],
    note: ['', Validators.maxLength(500)],
  });
}
```
```html
<form [formGroup]="form" (ngSubmit)="submit()" novalidate>
  <p class="hint">{{ 'validation.requiredLegend' | translate }}</p>
  <app-form-input formControlName="name" label="booking.name" autocomplete="name" />
  <app-form-input formControlName="email" type="email" label="auth.fields.email" autocomplete="email" />
  <app-form-input formControlName="phone" type="tel" label="auth.fields.phone" placeholder="auth.placeholders.phone" />
  <app-form-input formControlName="price" type="number" label="admin.services.form.price" step="0.01" min="0.01" />
  <app-form-input formControlName="date" type="date" label="booking.date" />
  <app-form-input formControlName="note" type="textarea" label="booking.note" [maxlength]="500" />
  <button type="submit">{{ 'common.save' | translate }}</button>
</form>
```

What it does for you:

- **Required fields are marked.** A field with `Validators.required` or `AppValidators.notBlank` gets a red `*` after its label and `aria-required="true"`. Put the `validation.requiredLegend` line ("Fields marked with * are required.") at the top of the form. Force the mark on or off with `[required]="true|false"`.
- **The error appears in red right under the field**, once the field is touched (the user left it) or after `form.markAllAsTouched()` in `submit()`. The field gets a red border, `aria-invalid="true"`, and `aria-describedby` points to the message, so screen readers read it.
- **Errors from the service show there too.** Call `applyApiFieldErrors(this.form, readApiError(error), {...})` in the error callback, as before. The service's translated message appears under the matching field.
- Spaces before and after the text are removed when the user leaves a text, email, tel, url, search or textarea field (never in a password).
- A `number` field gives the form a number, or `null` when it's empty.
- `label`, `placeholder` and `hint` take a translation key. Text without a key is shown as is.

| Input | What for |
|---|---|
| `label` (required) | Translation key of the label |
| `type` | One of the types above. Default: `text` |
| `inputId` | `id` of the input. The message gets `<inputId>-error`, the hint `<inputId>-hint`. Generated if you leave it out; give one when a test or a `<label>` elsewhere needs it |
| `placeholder`, `hint` | Translation keys |
| `autocomplete`, `inputmode`, `min`, `max`, `step`, `maxlength`, `rows`, `readonly` | Passed to the input |
| `required` | Forces the `*` on or off |
| `errorMessages` | Another message for an error, e.g. `[errorMessages]="{ pattern: 'billing.postalCodeInvalid' }"` |

Rules stay on the `FormControl`, not on the component: `min="0.01"` only changes the browser's arrows, `Validators.min` / `AppValidators.price` is what checks.

### Shared rules (`core/validation/app-validators.ts`)

Each one lets an empty value through: add `AppValidators.notBlank` (or `Validators.required`) when the field is required.

| Rule | Refuses | Error → message key | Backend twin |
|---|---|---|---|
| `AppValidators.notBlank` | empty, or only spaces | `required` → `validation.required` | `@NotBlank` |
| `AppValidators.email` | `alex`, `alex@email`, `a b@x.com` | `email` → `validation.email` | `@Email(regexp = ValidationPatterns.EMAIL)` |
| `AppValidators.phone` | `----------`, letters, too few digits | `phone` → `validation.phone` | `@ValidPhoneNumber` (billing), `@Pattern` + `Customer.normalizePhoneNumber` (customers), `@Pattern(ValidationPatterns.PHONE)` (barbers) |
| `AppValidators.price` | 0 or less, 3 decimals, over 999,999.99 | `positive`, `priceDecimals`, `max` | `@Positive @Digits(integer = 6, fraction = 2)` |
| `AppValidators.date({ notPast, notFuture })` | `2026-02-30`, a past or future date | `date`, `datePast`, `dateFuture` | `LocalDate` (+ `@FutureOrPresent` / `@PastOrPresent`) |
| `Validators.maxLength(n)` | longer than n | `maxlength` → `validation.maxLength` | `@Size(max = n)`, same n as the database column |

All messages are in the `validation` group of `en.json` / `fr.json`. `fieldError()` (`core/auth/form-errors.ts`) picks the message.

## 2. Backend: the same rules on the server

Every request DTO has `@Valid` in the controller and one constraint per frontend rule (table above), with a message key from `messages.properties` / `messages_fr.properties`. A failure returns **422** with one message per field in `fieldErrors`, already in the user's language:

```json
{ "status": 422, "message": "Some fields are invalid.",
  "fieldErrors": { "email": "Enter a valid email address.", "phoneNumber": "Enter a valid phone number, for example 514-555-0123." } }
```

Copy the pattern of `CustomerSignupRequestModel`, `ServiceRequestModel` or `ShopBillingSettingsRequestDTO`:

```java
public record BookingRequestDTO(
        @NotBlank(message = "{validation.required}") @Size(max = 80, message = "{validation.tooLong}") String name,
        @NotBlank(message = "{validation.required}")
        @Email(regexp = ValidationPatterns.EMAIL, message = "{validation.email.invalid}") String email,
        @NotNull(message = "{validation.required}") @FutureOrPresent(message = "{validation.date.past}") LocalDate date,
        @NotNull(message = "{validation.required}") @Positive @Digits(integer = 6, fraction = 2) BigDecimal price) { }
```

- Format patterns shared with the frontend are in `utils/validation/ValidationPatterns.java`. If you change one, change `app-validators.ts` in the same PR.
- A date is a `LocalDate`: `2026-02-30` can't be read and returns 422 on its own.
- Rules that need the database (email already used, slot already booked) are checked in the service layer and thrown as `ConflictException("error.…", "field")` → 409 under that field.
- The domain object keeps its own checks too (e.g. `Customer.normalizePhoneNumber`), for code paths that don't come from a controller.

## 3. Cleaning text: no XSS

Every service has `utils/sanitization/` (copied in every service, like the error handler). `InputSanitizationConfig` makes the controllers' JSON reader pass **every string of every request body** through `InputSanitizer.clean()`, *before* `@Valid` runs:

| Sent | Saved |
|---|---|
| `"  Alex  "` | `"Alex"` |
| `"<b>Alex</b>"` | `"Alex"` |
| `"<script>alert(1)</script>Alex"` | `"Alex"` (script removed with its content) |
| `"<img src=x onerror=alert(1)>"` | `""` → `@NotBlank` refuses it: 422 "This field is required." |
| `"Fade & Beard"`, `"O'Brien"`, `"5 < 10"` | unchanged |
| `"Line 1\r\nLine 2"` | `"Line 1\nLine 2"` (new lines kept, made the same) |
| control characters, invisible direction-changing characters (U+202E…) | removed |

Nothing to do in a new DTO: it's automatic. Two things to know:

- **`@RawInput`** keeps one field exactly as sent. Only for values that are never shown as text and must not change, like the signup password (Auth0 receives it as typed). A `@RawInput` field needs its own strict rule.
- Only request **bodies** are cleaned. Query parameters, path variables and headers are not (a header can hold a key that must stay exact). Don't save them as text: give them a type (`UUID`, `LocalDate`, an enum).

The cleaning is the second layer. The first is that **text is never put into HTML unescaped**:

- Angular escapes `{{ }}` and `[property]` bindings. Never use `[innerHTML]`, `bypassSecurityTrust…()` or `ElementRef.nativeElement.innerHTML` with user text.
- E-mails and invoice PDFs (not built yet): the HTML template must escape user text (e.g. Thymeleaf `th:text`, never `th:utext`).
- Links and images from users (`profilePhotoUrl`) must match `ValidationPatterns.HTTPS_URL`, so a `javascript:` URL can't be saved.

## 4. SQL injection

Every query goes through **Spring Data JPA**: derived methods (`findByEmail`) and `@Query` with `:named` parameters. Values are sent to PostgreSQL as bound parameters, separately from the SQL text, so `Robert'); DROP TABLE customers;--` is saved as a name and runs nothing (`BarberServiceRepositoryTest.save_withSqlInTheName_…`). That's also why the cleaning keeps apostrophes: removing them would break real names like O'Brien and add no protection.

Rules for every PR:

- **Never** build SQL or JPQL by joining strings (`"… where name = '" + name + "'"`), not even in `createNativeQuery` or a `JdbcTemplate`. Use `:param` / `?` placeholders.
- A sort column or direction chosen by the user goes through a fixed list (`Sort.by` with an enum), never into the query text.
- Lengths in `@Size` match the database columns, so a long value is a 422, not a 500.


## Known limits

| Limit | Reason |
|---|---|
| `utils/sanitization/` is copied in all 7 services | Same reason as the error handler: each service is built alone in Docker. A shared module is the same follow-up as `common-errors`. |
| Text with `<` followed by a letter loses that part (`"a<b"` → `"a"`) | It's read as the start of an HTML tag. No field of the shop needs that. |
| Customers and barbers phone rules on the server are less strict than the form (barbers only checks the characters) | Customers also checks the number when saving (`Customer.normalizePhoneNumber`). Barbers should store E.164 like the others: follow-up with the employee-management owner. |
