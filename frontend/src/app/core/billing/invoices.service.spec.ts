import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import { SILENT_ERRORS } from '../errors/error.interceptor';
import { InvoicesService, resendErrorKey } from './invoices.service';

describe('InvoicesService', () => {
  let service: InvoicesService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(InvoicesService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('searches by text and date', async () => {
    const result = firstValueFrom(service.search('Léa & co', '2027-01-05'));
    const req = http.expectOne((r) => r.url === '/api/v1/invoices');
    expect(req.request.method).toBe('GET');
    expect(req.request.params.get('search')).toBe('Léa & co');
    expect(req.request.params.get('date')).toBe('2027-01-05');
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush({ invoices: [], more: false });
    expect(await result).toEqual({ invoices: [], more: false });
  });

  it('leaves out empty filters', () => {
    service.search('', '').subscribe();
    http.expectOne('/api/v1/invoices').flush({ invoices: [], more: false });
  });

  it('resends an invoice to the given address without a global error toast', () => {
    service.resend('i-1', 'new@example.com').subscribe();
    const req = http.expectOne('/api/v1/invoices/i-1/resend');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ email: 'new@example.com' });
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush({});
  });

  it('explains why a resend failed', () => {
    expect(resendErrorKey(409)).toBe('admin.invoices.errors.stillSending');
    expect(resendErrorKey(0)).toBe('auth.errors.unavailable');
    expect(resendErrorKey(502)).toBe('admin.invoices.errors.notSent');
  });
});
