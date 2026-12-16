import { HttpErrorResponse } from '@angular/common/http';
import { AbstractControl, FormGroup } from '@angular/forms';

// An error to show under a field: a translation key (with params), or text already translated by the backend.
export interface FieldError {
  key?: string;
  params?: Record<string, unknown>;
  text?: string;
}

// The parts of the backend's HttpErrorInfo the forms need.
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

export function fieldError(
  control: AbstractControl,
  messages: Record<string, string> = {},
): FieldError | null {
  const errors = control.errors;
  if (!errors || !control.touched) {
    return null;
  }
  if (errors['taken']) return { key: errors['taken'] };
  if (errors['server']) return { text: errors['server'] };

  const name = Object.keys(errors).find((error) => messages[error]);
  if (name) return { key: messages[name], params: paramsOf(errors[name]) };

  if (errors['required']) return { key: 'validation.required' };
  if (errors['email']) return { key: 'validation.email' };
  if (errors['phone']) return { key: 'validation.phone' };
  if (errors['password']) return { key: 'validation.password' };
  if (errors['minlength']) {
    return { key: 'validation.minLength', params: { min: errors['minlength'].requiredLength } };
  }
  if (errors['maxlength']) {
    return { key: 'validation.maxLength', params: { max: errors['maxlength'].requiredLength } };
  }
  // Kept for the forms that check the phone with Validators.pattern(PHONE_PATTERN).
  // New forms use AppValidators.phone, and pass `messages` for any other pattern.
  if (errors['pattern']) return { key: 'validation.phone' };
  if (errors['positive']) return { key: 'validation.positive' };
  if (errors['wholeNumber']) return { key: 'validation.wholeNumber' };
  if (errors['price']) return { key: 'validation.price' };
  if (errors['priceDecimals']) return { key: 'validation.priceDecimals' };
  if (errors['date']) return { key: 'validation.date' };
  if (errors['datePast']) return { key: 'validation.datePast' };
  if (errors['dateFuture']) return { key: 'validation.dateFuture' };

  // After the more precise rules above: a number input with a min attribute also gets Validators.min.
  if (errors['min']) return { key: 'validation.min', params: { min: errors['min'].min } };
  if (errors['max']) return { key: 'validation.max', params: { max: errors['max'].max } };
  return { key: 'validation.invalid' };
}

function paramsOf(error: unknown): Record<string, unknown> | undefined {
  return error && typeof error === 'object' ? (error as Record<string, unknown>) : undefined;
}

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

// Translation key for an error that is not about one field.
export function generalErrorKey(apiError: ApiError): string {
  if (apiError.status === 0 || apiError.status === 503) return 'auth.errors.unavailable';
  return 'auth.errors.generic';
}
