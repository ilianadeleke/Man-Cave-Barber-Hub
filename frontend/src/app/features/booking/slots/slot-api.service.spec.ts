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

  it('asks for a week of free times for a service', () => {
    api.getWeek('s-1', '2027-01-04').subscribe();

    const req = http.expectOne((r) => r.url === '/api/v1/appointments/slots/week');
    expect(req.request.method).toBe('GET');
    expect(req.request.params.get('serviceId')).toBe('s-1');
    expect(req.request.params.get('from')).toBe('2027-01-04');
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush({ days: [] });
  });

  it('books with only the choices, never the customer or the price', () => {
    const request = { serviceId: 's-1', barberId: 'b-1', date: '2027-01-05', startTime: '11:00' };
    api.book(request).subscribe();

    const req = http.expectOne('/api/v1/appointments');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(request);
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush({});
  });

  it('reads one appointment of the customer', () => {
    api.getAppointment('a-1').subscribe();

    const req = http.expectOne('/api/v1/appointments/a-1');
    expect(req.request.method).toBe('GET');
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush({});
  });
});
