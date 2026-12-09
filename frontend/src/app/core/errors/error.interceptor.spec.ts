import {
  HttpClient,
  HttpErrorResponse,
  provideHttpClient,
  withInterceptors,
} from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { errorInterceptor, silentErrors } from './error.interceptor';
import { ErrorService } from './error.service';

describe('errorInterceptor', () => {
  let http: HttpClient;
  let backend: HttpTestingController;
  let errors: ErrorService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([errorInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
    errors = TestBed.inject(ErrorService);
  });

  afterEach(() => backend.verify());

  it('sends a request ID with API calls', () => {
    http.get('/api/v1/services').subscribe();

    const req = backend.expectOne('/api/v1/services');
    expect(req.request.headers.get('X-Request-Id')).toMatch(/^[0-9a-f-]{36}$/);
    req.flush([]);
  });

  it('does not touch calls outside the API', () => {
    http.get('/i18n/en.json').subscribe();

    const req = backend.expectOne('/i18n/en.json');
    expect(req.request.headers.has('X-Request-Id')).toBe(false);
    req.flush({});
  });

  it('shows a toast and passes the original HttpErrorResponse on', () => {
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
  });

  it('does not show a toast when the caller asked for silentErrors()', () => {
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
});
