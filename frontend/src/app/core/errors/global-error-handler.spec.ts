import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ErrorService } from './error.service';
import { GlobalErrorHandler } from './global-error-handler';

describe('GlobalErrorHandler', () => {
  let handler: GlobalErrorHandler;
  let backend: HttpTestingController;
  let errors: ErrorService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [GlobalErrorHandler, provideHttpClient(), provideHttpClientTesting()],
    });
    handler = TestBed.inject(GlobalErrorHandler);
    backend = TestBed.inject(HttpTestingController);
    errors = TestBed.inject(ErrorService);
    vi.spyOn(console, 'error').mockImplementation(() => undefined);
  });

  afterEach(() => {
    backend.verify();
    vi.restoreAllMocks();
  });

  it('shows a message and reports the error to the server', () => {
    handler.handleError(new TypeError('x is undefined'));

    expect(errors.notices()[0].messageKey).toBe('errors.unexpected');
    const req = backend.expectOne('/api/v1/client-errors');
    expect(req.request.method).toBe('POST');
    expect(req.request.body.message).toBe('TypeError: x is undefined');
    req.flush(null, { status: 202, statusText: 'Accepted' });
  });

  it('ignores API errors, which the interceptor already showed', () => {
    handler.handleError({
      status: 404,
      code: 'NOT_FOUND',
      messageKey: 'errors.notFound',
      fieldErrors: {},
      requestId: null,
    });

    expect(errors.notices()).toEqual([]);
    backend.expectNone('/api/v1/client-errors');
  });

  it('sends at most 5 reports per minute', () => {
    for (let i = 0; i < 7; i++) handler.handleError(new Error(`error ${i}`));

    expect(backend.match('/api/v1/client-errors').length).toBe(5);
  });
});
