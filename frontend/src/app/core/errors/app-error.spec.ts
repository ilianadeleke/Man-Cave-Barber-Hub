import { HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { newRequestId, shortReference, toAppError } from './app-error';

describe('toAppError', () => {
  it('keeps the message and field errors translated by the service', () => {
    const error = new HttpErrorResponse({
      status: 409,
      headers: new HttpHeaders({ 'X-Request-Id': 'from-header' }),
      error: {
        status: 409,
        path: '/api/v1/customers/signup',
        message: 'An account already uses this email address.',
        fieldErrors: { email: 'An account already uses this email address.' },
        requestId: 'from-body',
      },
    });

    const appError = toAppError(error, 'sent-id');

    expect(appError.message).toBe('An account already uses this email address.');
    expect(appError.messageKey).toBe('errors.conflict');
    expect(appError.fieldErrors).toEqual({ email: 'An account already uses this email address.' });
    expect(appError.requestId).toBe('from-header');
  });

  it('uses our own message when the server could not be reached', () => {
    const appError = toAppError(new HttpErrorResponse({ status: 0 }), 'sent-id');

    expect(appError.message).toBeNull();
    expect(appError.messageKey).toBe('errors.network');
    expect(appError.requestId).toBe('sent-id');
  });

  it('uses our own message for gateway errors, which have no translated message', () => {
    const appError = toAppError(
      new HttpErrorResponse({ status: 503, error: { error: 'Service Unavailable' } }),
    );

    expect(appError.message).toBeNull();
    expect(appError.messageKey).toBe('errors.unavailable');
  });

  it('uses our own message for server errors, which tells the user what to do next', () => {
    const appError = toAppError(
      new HttpErrorResponse({
        status: 500,
        error: { message: 'Something went wrong. Please try again.', fieldErrors: {} },
      }),
    );

    expect(appError.message).toBeNull();
    expect(appError.messageKey).toBe('errors.unexpected');
  });
});

describe('shortReference', () => {
  it('keeps the first 8 characters in capitals', () => {
    expect(shortReference('3f2b8c1e-0000-4000-8000-000000000001')).toBe('3F2B8C1E');
    expect(shortReference(null)).toBeNull();
  });
});

describe('newRequestId', () => {
  it('makes a UUID', () => {
    expect(newRequestId()).toMatch(/^[0-9a-f-]{36}$/);
  });
});
