import { HttpErrorResponse } from '@angular/common/http';
import { FormControl, FormGroup, Validators } from '@angular/forms';
import { positive, wholeNumber } from '../catalog/catalog.models';
import { applyApiFieldErrors, fieldError, generalErrorKey, readApiError } from './form-errors';

describe('form errors', () => {
  it('shows nothing until the field is touched', () => {
    const control = new FormControl('', Validators.required);
    expect(fieldError(control)).toBeNull();

    control.markAsTouched();
    expect(fieldError(control)).toEqual({ key: 'validation.required' });
  });

  it('gives the minimum length to the translation', () => {
    const control = new FormControl('short', Validators.minLength(8));
    control.markAsTouched();
    expect(fieldError(control)).toEqual({ key: 'validation.minLength', params: { min: 8 } });
  });

  it('says when a number must be greater than 0 or whole', () => {
    const price = new FormControl(0, positive);
    price.markAsTouched();
    expect(fieldError(price)).toEqual({ key: 'validation.positive' });

    const duration = new FormControl(30.5, wholeNumber);
    duration.markAsTouched();
    expect(fieldError(duration)).toEqual({ key: 'validation.wholeNumber' });
  });

  it('gives a message for the phone, price, date and min/max rules', () => {
    const cases: [Record<string, unknown>, unknown][] = [
      [{ phone: true }, { key: 'validation.phone' }],
      [{ password: true }, { key: 'validation.password' }],
      [{ price: true }, { key: 'validation.price' }],
      [{ priceDecimals: true }, { key: 'validation.priceDecimals' }],
      [{ date: true }, { key: 'validation.date' }],
      [{ datePast: true }, { key: 'validation.datePast' }],
      [{ dateFuture: true }, { key: 'validation.dateFuture' }],
      [{ min: { min: 1, actual: 0 } }, { key: 'validation.min', params: { min: 1 } }],
      [{ max: { max: 100, actual: 120 } }, { key: 'validation.max', params: { max: 100 } }],
    ];
    for (const [errors, expected] of cases) {
      const control = new FormControl('x');
      control.setErrors(errors);
      control.markAsTouched();
      expect(fieldError(control)).toEqual(expected);
    }
  });

  it('uses the message a form gives for an error, with its values', () => {
    const control = new FormControl('abc', Validators.pattern(/^\d+$/));
    control.markAsTouched();

    expect(fieldError(control, { pattern: 'billing.postalCode' })).toMatchObject({
      key: 'billing.postalCode',
      params: { actualValue: 'abc' },
    });
  });

  it('reads the field errors of a backend error', () => {
    const error = new HttpErrorResponse({
      status: 422,
      error: { message: 'Some fields are invalid.', fieldErrors: { password: 'Too weak' } },
    });
    expect(readApiError(error)).toEqual({ status: 422, fieldErrors: { password: 'Too weak' } });
  });

  it('puts a 409 on email as a "taken" error and a 422 as the backend text', () => {
    const form = new FormGroup({ email: new FormControl('a@b.c'), password: new FormControl('x') });

    applyApiFieldErrors(
      form,
      { status: 409, fieldErrors: { email: 'used' } },
      { email: 'auth.signup.emailTaken' },
    );
    expect(fieldError(form.controls.email)).toEqual({ key: 'auth.signup.emailTaken' });

    applyApiFieldErrors(form, { status: 422, fieldErrors: { password: 'Trop faible' } }, {});
    expect(fieldError(form.controls.password)).toEqual({ text: 'Trop faible' });
  });

  it('says the servers are unavailable when the request never got an answer', () => {
    expect(generalErrorKey({ status: 0, fieldErrors: {} })).toBe('auth.errors.unavailable');
    expect(generalErrorKey({ status: 500, fieldErrors: {} })).toBe('auth.errors.generic');
  });
});
