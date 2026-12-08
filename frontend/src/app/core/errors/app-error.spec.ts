import { HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { isAppError, newRequestId, shortReference, toAppError } from './app-error';

describe('toAppError', () => {
  it('reads the code, field errors and request ID from a service error', () => {
    const error = new HttpErrorResponse({
      status: 422,
      headers: new HttpHeaders({ 'X-Request-Id': 'from-header' }),
      error: {
        status: 422,
        code: 'VALIDATION_FAILED',
        message: 'Some fields are invalid',
        fieldErrors: { email: 'must be a well-formed email address' },
        requestId: 'from-body',
      },
    });

    const appError = toAppError(error, 'sent-id');

    expect(appError.code).toBe('VALIDATION_FAILED');
    expect(appError.messageKey).toBe('errors.validationFailed');
    expect(appError.fieldErrors).toEqual({ email: 'must be a well-formed email address' });
    expect(appError.requestId).toBe('from-header');
  });

  it('uses the request ID we sent when the server could not be reached', () => {
    const appError = toAppError(new HttpErrorResponse({ status: 0 }), 'sent-id');

    expect(appError.code).toBe('NETWORK');
    expect(appError.messageKey).toBe('errors.network');
    expect(appError.requestId).toBe('sent-id');
  });

  it('falls back on the status for gateway errors without a code', () => {
    const appError = toAppError(
      new HttpErrorResponse({ status: 503, error: { error: 'Service Unavailable' } }),
    );

    expect(appError.code).toBe('UNAVAILABLE');
    expect(appError.messageKey).toBe('errors.unavailable');
  });

  it('uses the status message for an unknown feature code', () => {
    const appError = toAppError(new HttpErrorResponse({ status: 409, error: { code: 'NEW_CODE' } }));

    expect(appError.code).toBe('NEW_CODE');
    expect(appError.messageKey).toBe('errors.conflict');
  });

  it('is recognised by isAppError', () => {
    expect(isAppError(toAppError(new HttpErrorResponse({ status: 500 })))).toBe(true);
    expect(isAppError(new Error('x'))).toBe(false);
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
