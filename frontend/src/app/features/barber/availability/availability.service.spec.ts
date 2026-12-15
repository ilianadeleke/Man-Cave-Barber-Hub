import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { SILENT_ERRORS } from '../../../core/errors/error.interceptor';
import { TimeOffRequest, WorkingDay } from './availability.models';
import { AvailabilityService } from './availability.service';

const ME = '/api/v1/barbers/me';
const days: WorkingDay[] = [
  {
    dayOfWeek: 1,
    working: true,
    startTime: '10:00',
    endTime: '19:00',
    breakStart: null,
    breakEnd: null,
  },
];
const timeOff: TimeOffRequest = {
  startDate: '2099-01-02',
  endDate: '2099-01-02',
  fullDay: true,
  startTime: null,
  endTime: null,
  reason: null,
};

describe('AvailabilityService', () => {
  let service: AvailabilityService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AvailabilityService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('reads the logged-in barber availability without the global error toast', () => {
    service.getMine().subscribe();
    const req = http.expectOne({ method: 'GET', url: `${ME}/availability` });
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush({});
  });

  it('checks and saves the week', () => {
    service.checkWeek(days).subscribe();
    expect(
      http.expectOne({ method: 'POST', url: `${ME}/availability/check` }).request.body,
    ).toEqual({
      days,
    });
    service.saveWeek(days).subscribe();
    expect(http.expectOne({ method: 'PUT', url: `${ME}/availability` }).request.body).toEqual({
      days,
    });
  });

  it('checks, adds and removes time off', () => {
    service.checkTimeOff(timeOff).subscribe();
    expect(http.expectOne({ method: 'POST', url: `${ME}/time-off/check` }).request.body).toEqual(
      timeOff,
    );
    service.addTimeOff(timeOff).subscribe();
    expect(http.expectOne({ method: 'POST', url: `${ME}/time-off` }).request.body).toEqual(timeOff);
    service.removeTimeOff('a/b').subscribe();
    http.expectOne({ method: 'DELETE', url: `${ME}/time-off/a%2Fb` });
  });

  it('reads the weekly shop hours', () => {
    let result: unknown;
    service.getShopHours().subscribe((value) => (result = value));
    http
      .expectOne({ method: 'GET', url: '/api/v1/shop-hours' })
      .flush({ weeklyHours: [{ dayOfWeek: 1 }], closedDates: [] });
    expect(result).toEqual([{ dayOfWeek: 1 }]);
  });
});
