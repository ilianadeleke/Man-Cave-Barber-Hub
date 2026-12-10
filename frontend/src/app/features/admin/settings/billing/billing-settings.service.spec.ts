import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { SILENT_ERRORS } from '../../../../core/errors/error.interceptor';
import { ShopBillingSettingsRequest } from './billing-settings.models';
import { BillingSettingsService } from './billing-settings.service';

describe('BillingSettingsService', () => {
  let service: BillingSettingsService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(BillingSettingsService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('shows its errors in the billing form instead of in a toast', () => {
    service.get().subscribe({ error: () => undefined });
    service.save({} as ShopBillingSettingsRequest).subscribe({ error: () => undefined });

    const requests = http.match('/api/v1/invoices/settings');
    expect(requests.map((req) => req.request.method)).toEqual(['GET', 'PUT']);
    for (const req of requests) {
      expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
      req.flush(null, { status: 500, statusText: 'Server Error' });
    }
  });
});
