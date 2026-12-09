import { HttpErrorResponse, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from '@auth0/auth0-angular';
import { of } from 'rxjs';
import { ErrorService } from './error.service';
import { GlobalErrorHandler } from './global-error-handler';

describe('GlobalErrorHandler', () => {
  let backend: HttpTestingController;
  let errors: ErrorService;

  function setUp(auth?: object): GlobalErrorHandler {
    TestBed.configureTestingModule({
      providers: [
        GlobalErrorHandler,
        provideHttpClient(),
        provideHttpClientTesting(),
        ...(auth ? [{ provide: AuthService, useValue: auth }] : []),
      ],
    });
    backend = TestBed.inject(HttpTestingController);
    errors = TestBed.inject(ErrorService);
    vi.spyOn(console, 'error').mockImplementation(() => undefined);
    return TestBed.inject(GlobalErrorHandler);
  }

  afterEach(() => {
    backend.verify();
    vi.restoreAllMocks();
  });

  it('shows a message and reports the error name and stack frames, without the message text', () => {
    const handler = setUp();
    const error = new TypeError('alex@mail.com is undefined');
    error.stack = 'TypeError: alex@mail.com is undefined\n    at signUp (main.js:10:5)';

    handler.handleError(error);

    expect(errors.notices()[0].messageKey).toBe('errors.unexpected');
    const req = backend.expectOne('/api/v1/client-errors');
    expect(req.request.method).toBe('POST');
    expect(errors.notices()[0].requestId).toBe(req.request.headers.get('X-Request-Id'));
    expect(req.request.body.message).toBe('TypeError');
    expect(req.request.body.stack).toBe('    at signUp (main.js:10:5)');
    expect(JSON.stringify(req.request.body)).not.toContain('alex@mail.com');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush(null, { status: 202, statusText: 'Accepted' });
  });

  it('sends the access token when the user is logged in, so the report is logged with the user', () => {
    const handler = setUp({
      isAuthenticated$: of(true),
      getAccessTokenSilently: () => of('token-123'),
    });

    handler.handleError(new Error('crash'));

    const req = backend.expectOne('/api/v1/client-errors');
    expect(req.request.headers.get('Authorization')).toBe('Bearer token-123');
    req.flush(null, { status: 202, statusText: 'Accepted' });
  });

  it('sends no token when the user is logged out', () => {
    const handler = setUp({ isAuthenticated$: of(false) });

    handler.handleError(new Error('crash'));

    const req = backend.expectOne('/api/v1/client-errors');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush(null, { status: 202, statusText: 'Accepted' });
  });

  it('shows "session expired" for an Auth0 session error and sends no crash report', () => {
    const handler = setUp();

    handler.handleError({ error: 'login_required', error_description: 'Login required' });

    expect(errors.notices()[0].messageKey).toBe('errors.sessionExpired');
    backend.expectNone('/api/v1/client-errors');
  });

  it('ignores API errors, which the interceptor already showed', () => {
    const handler = setUp();

    handler.handleError(new HttpErrorResponse({ status: 404 }));

    expect(errors.notices()).toEqual([]);
    backend.expectNone('/api/v1/client-errors');
  });

  it('sends at most 5 reports per minute', () => {
    const handler = setUp();

    for (let i = 0; i < 7; i++) handler.handleError(new Error(`error ${i}`));

    expect(backend.match('/api/v1/client-errors').length).toBe(5);
  });
});
