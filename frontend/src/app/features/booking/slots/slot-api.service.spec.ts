import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { SILENT_ERRORS } from '../../../core/errors/error.interceptor';
import { SlotApiService } from './slot-api.service';

describe('SlotApiService', () => {
  let api: SlotApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(SlotApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('asks for one barber’s free slots on a date', () => {
    api.getFreeSlots('s-1', 'b-1', '2027-01-04').subscribe();

    const req = http.expectOne((r) => r.url === '/api/v1/appointments/slots');
    expect(req.request.method).toBe('GET');
    expect(req.request.params.get('serviceId')).toBe('s-1');
    expect(req.request.params.get('barberId')).toBe('b-1');
    expect(req.request.params.get('date')).toBe('2027-01-04');
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush({ slots: [] });
  });

  it('leaves barberId out for No preference', () => {
    api.getFreeSlots('s-1', null, '2027-01-04').subscribe();

    const req = http.expectOne((r) => r.url === '/api/v1/appointments/slots');
    expect(req.request.params.has('barberId')).toBe(false);
    req.flush({ slots: [] });
  });
});
