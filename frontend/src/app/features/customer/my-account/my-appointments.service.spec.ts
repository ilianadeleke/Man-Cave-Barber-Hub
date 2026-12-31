import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { SILENT_ERRORS } from '../../../core/errors/error.interceptor';
import { MyAppointmentsService } from './my-appointments.service';

describe('MyAppointmentsService', () => {
  let service: MyAppointmentsService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(MyAppointmentsService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('reads the customer’s own appointments, showing errors in the page', () => {
    service.getMine().subscribe();

    const req = http.expectOne('/api/v1/appointments/mine');
    expect(req.request.method).toBe('GET');
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush({ cancellationNoticeHours: 24, upcoming: [], history: [] });
  });

  it('cancels one appointment', () => {
    service.cancel('a/1').subscribe();

    const req = http.expectOne('/api/v1/appointments/a%2F1/cancel');
    expect(req.request.method).toBe('POST');
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush({});
  });
});
