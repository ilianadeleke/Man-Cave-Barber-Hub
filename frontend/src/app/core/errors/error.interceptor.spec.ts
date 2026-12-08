import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AppError } from './app-error';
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

  it('shows a toast and gives the caller an AppError', () => {
    let received: AppError | undefined;
    http.post('/api/v1/appointments', {}).subscribe({ error: (e: AppError) => (received = e) });

    const req = backend.expectOne('/api/v1/appointments');
    const sentId = req.request.headers.get('X-Request-Id');
    req.flush({ code: 'NOT_FOUND' }, { status: 404, statusText: 'Not Found' });

    expect(received?.messageKey).toBe('errors.notFound');
    expect(received?.requestId).toBe(sentId);
    expect(errors.notices().map((n) => n.messageKey)).toEqual(['errors.notFound']);
  });

  it('does not show a toast when the caller asked for silentErrors()', () => {
    let received: AppError | undefined;
    http
      .post('/api/v1/appointments', {}, { context: silentErrors() })
      .subscribe({ error: (e: AppError) => (received = e) });

    backend
      .expectOne('/api/v1/appointments')
      .flush({ code: 'UNEXPECTED' }, { status: 500, statusText: 'Server Error' });

    expect(received?.code).toBe('UNEXPECTED');
    expect(errors.notices()).toEqual([]);
  });
});
