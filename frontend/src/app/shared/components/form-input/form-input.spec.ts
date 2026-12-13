import { Component } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslateService, provideTranslateService } from '@ngx-translate/core';
import { applyApiFieldErrors } from '../../../core/auth/form-errors';
import { AppValidators } from '../../../core/validation/app-validators';
import { FormInput } from './form-input';

@Component({
  imports: [ReactiveFormsModule, FormInput],
  template: `
    <form [formGroup]="form">
      <app-form-input
        formControlName="name"
        label="fields.name"
        inputId="name"
        hint="fields.nameHint"
      />
      <app-form-input formControlName="email" type="email" label="fields.email" inputId="email" />
      <app-form-input
        formControlName="password"
        type="password"
        label="fields.password"
        inputId="password"
      />
      <app-form-input
        formControlName="price"
        type="number"
        label="fields.price"
        inputId="price"
        step="0.01"
      />
      <app-form-input
        formControlName="postalCode"
        label="fields.postalCode"
        inputId="postal-code"
        [errorMessages]="{ pattern: 'fields.postalCodeInvalid' }"
      />
      <app-form-input formControlName="note" type="textarea" label="Note" inputId="note" />
    </form>
  `,
})
class HostForm {
  readonly form = new FormGroup({
    name: new FormControl('', { nonNullable: true, validators: AppValidators.notBlank }),
    email: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, AppValidators.email],
    }),
    password: new FormControl('', { nonNullable: true, validators: Validators.required }),
    price: new FormControl<number | null>(null, [Validators.required, AppValidators.price]),
    postalCode: new FormControl('', {
      nonNullable: true,
      validators: Validators.pattern(/^[A-Z]\d[A-Z] ?\d[A-Z]\d$/),
    }),
    note: new FormControl('', { nonNullable: true }),
  });
}

describe('FormInput', () => {
  let fixture: ComponentFixture<HostForm>;
  let page: HTMLElement;
  let form: HostForm['form'];

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [HostForm],
      providers: [provideTranslateService()],
    }).compileComponents();

    const translate = TestBed.inject(TranslateService);
    translate.setTranslation('en', {
      fields: { name: 'Name', email: 'Email', nameHint: 'As on your ID' },
      validation: { required: 'This field is required.', email: 'Enter a valid email address.' },
    });
    translate.use('en');

    fixture = TestBed.createComponent(HostForm);
    page = fixture.nativeElement;
    form = fixture.componentInstance.form;
    await fixture.whenStable();
  });

  function field(id: string): HTMLInputElement {
    return page.querySelector(`#${id}`) as HTMLInputElement;
  }

  function errorOf(id: string): HTMLElement | null {
    return page.querySelector(`#${id}-error`);
  }

  async function type(id: string, value: string) {
    const input = field(id);
    input.value = value;
    input.dispatchEvent(new Event('input'));
    input.dispatchEvent(new Event('blur'));
    await fixture.whenStable();
  }

  it('shows the translated label, linked to its input', () => {
    const label = page.querySelector('label[for="name"]')!;
    expect(label.textContent).toContain('Name');
    expect(field('name').tagName).toBe('INPUT');
  });

  it('shows text that is not a translation key as is', () => {
    expect(page.querySelector('label[for="note"]')!.textContent).toContain('Note');
    expect(field('note').tagName).toBe('TEXTAREA');
  });

  it('marks required fields with a * and aria-required, and only those', () => {
    for (const id of ['name', 'email', 'password', 'price']) {
      expect(page.querySelector(`label[for="${id}"] .required-marker`)).not.toBeNull();
      expect(field(id).getAttribute('aria-required')).toBe('true');
    }
    for (const id of ['postal-code', 'note']) {
      expect(page.querySelector(`label[for="${id}"] .required-marker`)).toBeNull();
      expect(field(id).hasAttribute('aria-required')).toBe(false);
    }
  });

  it('shows no error before the user touches the field', () => {
    expect(page.querySelectorAll('.field-error').length).toBe(0);
    expect(field('name').getAttribute('aria-invalid')).toBe('false');
  });

  it('shows the error under each empty required field when the form is submitted', async () => {
    form.markAllAsTouched();
    await fixture.whenStable();

    expect(page.querySelectorAll('.field-error').length).toBe(4);
    const error = errorOf('name')!;
    expect(error.textContent).toContain('This field is required.');
    expect(field('name').getAttribute('aria-invalid')).toBe('true');
    expect(field('name').getAttribute('aria-describedby')).toBe('name-hint name-error');
    // The message comes right after the field (the hint is first, then the error).
    expect(error.previousElementSibling?.id).toBe('name-hint');
  });

  it('refuses a name made only of spaces', async () => {
    await type('name', '    ');

    expect(form.controls.name.value).toBe('');
    expect(errorOf('name')!.textContent).toContain('This field is required.');
  });

  it('checks the email format once the user leaves the field', async () => {
    await type('email', 'alex@email');
    expect(errorOf('email')!.textContent).toContain('Enter a valid email address.');

    await type('email', 'alex.martin@email.com');
    expect(errorOf('email')).toBeNull();
    expect(form.controls.email.value).toBe('alex.martin@email.com');
  });

  it('removes spaces around text, but never in a password', async () => {
    await type('email', '  alex.martin@email.com ');
    await type('password', ' secret ');

    expect(form.controls.email.value).toBe('alex.martin@email.com');
    expect(field('email').value).toBe('alex.martin@email.com');
    expect(form.controls.password.value).toBe(' secret ');
  });

  it('gives the form a number for a number field, and null when it is emptied', async () => {
    await type('price', '25.5');
    expect(form.controls.price.value).toBe(25.5);

    await type('price', '');
    expect(form.controls.price.value).toBeNull();
    expect(errorOf('price')!.textContent).toContain('This field is required.');
  });

  it('shows the price rules', async () => {
    await type('price', '0');
    expect(errorOf('price')!.textContent).toContain('validation.positive');

    await type('price', '12.345');
    expect(errorOf('price')!.textContent).toContain('validation.priceDecimals');
  });

  it('shows the value the form already has', async () => {
    form.patchValue({ name: 'Alex', price: 30 });
    await fixture.whenStable();

    expect(field('name').value).toBe('Alex');
    expect(field('price').value).toBe('30');
  });

  it('uses the message given for an error instead of the shared one', async () => {
    await type('postal-code', 'nope');

    expect(errorOf('postal-code')!.textContent).toContain('fields.postalCodeInvalid');
  });

  it('shows the message the server sent for a field', async () => {
    applyApiFieldErrors(
      form,
      { status: 422, fieldErrors: { email: 'Entrez une adresse courriel valide.' } },
      {},
    );
    await fixture.whenStable();

    expect(errorOf('email')!.textContent).toContain('Entrez une adresse courriel valide.');
  });

  it('follows the disabled state of the control', async () => {
    form.controls.note.disable();
    await fixture.whenStable();
    expect(field('note').disabled).toBe(true);

    form.controls.note.enable();
    await fixture.whenStable();
    expect(field('note').disabled).toBe(false);
  });
});
