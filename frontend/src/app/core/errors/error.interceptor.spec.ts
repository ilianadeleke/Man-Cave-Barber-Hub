import {
  HttpClient,
  HttpErrorResponse,
  provideHttpClient,
  withInterceptors,
} from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { UserRole } from '../auth/authorization.config';
import { mockAuthorizationUser } from '../auth/authorization-test-support';
import { ErrorPageService } from './error-pages';
import { errorInterceptor, silentErrors } from './error.interceptor';
import { ErrorService } from './error.service';

describe('errorInterceptor', () => {
  let http: HttpClient;
  let backend: HttpTestingController;
  let errors: ErrorService;
  let open: ReturnType<typeof vi.spyOn>;

  function setUp(role: UserRole | null = null) {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([errorInterceptor])),
        provideHttpClientTesting(),
        provideRouter([]),
        { provide: AuthService, useValue: mockAuthorizationUser(role) },
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
    errors = TestBed.inject(ErrorService);
    open = vi.spyOn(TestBed.inject(ErrorPageService), 'open').mockImplementation(() => undefined);
  }

  function fail(status: number, options: { silent?: boolean } = {}): unknown {
    let received: unknown;
    const context = options.silent ? silentErrors() : undefined;
    http.get('/api/v1/services', { context }).subscribe({ error: (e) => (received = e) });
    const req = backend.expectOne('/api/v1/services');
    if (status === 0) {
      req.error(new ProgressEvent('error'));
    } else {
      req.flush({ message: 'x', fieldErrors: {} }, { status, statusText: 'Error' });
    }
    return received;
  }

  afterEach(() => backend.verify());

  it('sends a request ID with API calls', () => {
    setUp();
    http.get('/api/v1/services').subscribe();

    const req = backend.expectOne('/api/v1/services');
    expect(req.request.headers.get('X-Request-Id')).toMatch(/^[0-9a-f-]{36}$/);
    req.flush([]);
  });

  it('does not touch calls outside the API', () => {
    setUp();
    http.get('/i18n/en.json').subscribe();

    const req = backend.expectOne('/i18n/en.json');
    expect(req.request.headers.has('X-Request-Id')).toBe(false);
    req.flush({});
  });

  it('shows a toast and passes the original HttpErrorResponse on', () => {
    setUp();
    let received: unknown;
    http.get('/api/v1/services/42').subscribe({ error: (e) => (received = e) });

    const req = backend.expectOne('/api/v1/services/42');
    const sentId = req.request.headers.get('X-Request-Id');
    req.flush(
      { message: 'Service not found.', fieldErrors: {} },
      { status: 404, statusText: 'Not Found' },
    );

    expect(received).toBeInstanceOf(HttpErrorResponse);
    expect((received as HttpErrorResponse).status).toBe(404);
    expect(errors.notices()).toEqual([
      expect.objectContaining({ message: 'Service not found.', requestId: sentId }),
    ]);
    expect(open).not.toHaveBeenCalled();
  });

  it('does not show a toast when the caller asked for silentErrors()', () => {
    setUp();
    let received: unknown;
    http
      .post('/api/v1/customers/signup', {}, { context: silentErrors() })
      .subscribe({ error: (e) => (received = e) });

    backend
      .expectOne('/api/v1/customers/signup')
      .flush({ message: 'x', fieldErrors: {} }, { status: 409, statusText: 'Conflict' });

    expect(received).toBeInstanceOf(HttpErrorResponse);
    expect(errors.notices()).toEqual([]);
  });

  it.each([500, 502, 503])('opens Server error on a %i, without a toast', (status) => {
    setUp('CUSTOMER');
    const received = fail(status);

    expect(open).toHaveBeenCalledWith('serverError', expect.objectContaining({ status }));
    expect(errors.notices()).toEqual([]);
    expect((received as HttpErrorResponse).status).toBe(status);
  });

  it('gives the error page the request ID that was sent', () => {
    setUp('CUSTOMER');
    http.get('/api/v1/services').subscribe({ error: () => undefined });

    const req = backend.expectOne('/api/v1/services');
    const sentId = req.request.headers.get('X-Request-Id');
    req.flush(null, { status: 504, statusText: 'Gateway Timeout' });

    expect(open).toHaveBeenCalledWith(
      'serverError',
      expect.objectContaining({ status: 504, requestId: sentId }),
    );
  });

  it('opens No connection when the network fails', () => {
    setUp();
    fail(0);
    expect(open).toHaveBeenCalledWith('offline', expect.anything());
  });

  it('opens Access denied on a 403', () => {
    setUp('BARBER');
    fail(403);
    expect(open).toHaveBeenCalledWith('accessDenied', expect.anything());
  });

  it('opens Session expired on a 401 for a logged-in user', () => {
    setUp('CUSTOMER');
    fail(401);
    expect(open).toHaveBeenCalledWith('sessionExpired', expect.anything());
    expect(errors.notices()).toEqual([]);
  });

  it('keeps the toast for a 401 when nobody is logged in', () => {
    setUp(null);
    fail(401);
    expect(open).not.toHaveBeenCalled();
    expect(errors.notices()).toEqual([
      expect.objectContaining({ messageKey: 'errors.sessionExpired' }),
    ]);
  });

  it('leaves 5xx, network and 403 errors to callers that asked for silentErrors()', () => {
    setUp('ADMIN');
    fail(500, { silent: true });
    fail(0, { silent: true });
    fail(403, { silent: true });

    expect(open).not.toHaveBeenCalled();
    expect(errors.notices()).toEqual([]);
  });

  it('still opens Session expired for a silent request', () => {
    setUp('CUSTOMER');
    fail(401, { silent: true });
    expect(open).toHaveBeenCalledWith('sessionExpired', expect.anything());
  });
});
