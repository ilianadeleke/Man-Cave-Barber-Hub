import { HttpErrorResponse } from '@angular/common/http';
import { AbstractControl, FormGroup } from '@angular/forms';

/** An error to show under a field: a translation key (with params), or text already translated by the backend. */
export interface FieldError {
  key?: string;
  params?: Record<string, unknown>;
  text?: string;
}

/** The parts of the backend's HttpErrorInfo the forms need. */
export interface ApiError {
  status: number;
  fieldErrors: Record<string, string>;
}

export function readApiError(error: unknown): ApiError {
  if (error instanceof HttpErrorResponse) {
    const fieldErrors = error.error?.fieldErrors;
    return {
      status: error.status,
      fieldErrors: fieldErrors && typeof fieldErrors === 'object' ? fieldErrors : {},
    };
  }
  return { status: 0, fieldErrors: {} };
}

/**
 * The first error of a touched control, as a translation key from the shared "validation" group.
 * A "taken" error holds its own key; a "server" error holds text the backend already translated.
 */
export function fieldError(control: AbstractControl): FieldError | null {
  const errors = control.errors;
  if (!errors || !control.touched) {
    return null;
  }
  if (errors['taken']) return { key: errors['taken'] };
  if (errors['server']) return { text: errors['server'] };
  if (errors['required']) return { key: 'validation.required' };
  if (errors['email']) return { key: 'validation.email' };
  if (errors['minlength']) {
    return { key: 'validation.minLength', params: { min: errors['minlength'].requiredLength } };
  }
  if (errors['maxlength']) {
    return { key: 'validation.maxLength', params: { max: errors['maxlength'].requiredLength } };
  }
  if (errors['pattern']) return { key: 'validation.phone' };
  if (errors['positive']) return { key: 'validation.positive' };
  if (errors['wholeNumber']) return { key: 'validation.wholeNumber' };
  return { key: 'validation.invalid' };
}

/**
 * Puts the backend's field errors (422, or 409 on email/phone) on the matching form controls.
 *
 * @param takenKeys translation key to show for each field the backend says is already used (409)
 * @returns true if at least one error was placed on a field
 */
export function applyApiFieldErrors(
  form: FormGroup,
  apiError: ApiError,
  takenKeys: Record<string, string>,
): boolean {
  let placed = false;
  for (const [field, message] of Object.entries(apiError.fieldErrors)) {
    const control = form.get(field);
    if (!control) continue;
    const takenKey = apiError.status === 409 ? takenKeys[field] : undefined;
    control.setErrors(takenKey ? { taken: takenKey } : { server: message });
    control.markAsTouched();
    placed = true;
  }
  return placed;
}

/** Translation key for an error that is not about one field. */
export function generalErrorKey(apiError: ApiError): string {
  if (apiError.status === 0 || apiError.status === 503) return 'auth.errors.unavailable';
  return 'auth.errors.generic';
}
