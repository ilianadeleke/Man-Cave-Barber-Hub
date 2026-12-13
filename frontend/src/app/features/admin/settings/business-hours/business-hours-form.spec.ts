import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { BusinessHoursForm, shopToday } from './business-hours-form';
import { ShopSchedule } from './shop-hours.service';

const URL = '/api/v1/shop-hours';
const DATE = '2099-12-25';
const initial: ShopSchedule = {
  weeklyHours: Array.from({ length: 7 }, (_, i) => ({
    dayOfWeek: i + 1,
    openTime: i === 6 ? null : '09:00:00',
    closeTime: i === 6 ? null : '19:00:00',
    closed: i === 6,
  })),
  closedDates: [],
};

describe('BusinessHoursForm', () => {
  let fixture: ComponentFixture<BusinessHoursForm>;
  let form: BusinessHoursForm;
  let http: HttpTestingController;
  const text = () => fixture.nativeElement.textContent as string;
  function load() {
    http.expectOne({ method: 'GET', url: URL }).flush(initial);
    fixture.detectChanges();
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [BusinessHoursForm],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideTranslateService()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(BusinessHoursForm);
    form = fixture.componentInstance;
    fixture.detectChanges();
  });
  afterEach(() => http.verify());

  it('loads all weekdays and disables time inputs on closed days', () => {
    expect(text()).toContain('shopHours.loading');
    load();
    expect(fixture.nativeElement.querySelectorAll('.day')).toHaveLength(7);
    expect(fixture.nativeElement.querySelector('#open-7').disabled).toBe(true);
    expect(text()).toContain('shopHours.noDates');
  });

  it('allows retry after a load error', () => {
    http.expectOne(URL).flush(null, { status: 500, statusText: 'Server error' });
    fixture.detectChanges();
    expect(text()).toContain('shopHours.errors.load');
    form.load();
    load();
    expect(form.ready()).toBe(true);
  });

  it('saves the complete week and clears times for closed days', () => {
    load();
    form.changeDay(1, { openTime: '10:00' });
    form.changeDay(2, { closed: true });
    form.save();
    const req = http.expectOne({ method: 'PUT', url: URL });
    expect(req.request.body.weeklyHours).toHaveLength(7);
    expect(req.request.body.weeklyHours[0].openTime).toBe('10:00');
    expect(req.request.body.weeklyHours[1]).toEqual({
      dayOfWeek: 2,
      closed: true,
      openTime: null,
      closeTime: null,
    });
    req.flush({ weeklyHours: req.request.body.weeklyHours, closedDates: [] });
    fixture.detectChanges();
    expect(text()).toContain('shopHours.saved');
  });

  it('rejects reversed, equal and missing times on open days', () => {
    load();
    for (const closeTime of ['08:00', '09:00', '']) {
      form.changeDay(1, { closeTime });
      expect(form.invalid()).toBe(true);
      form.save();
      http.expectNone({ method: 'PUT', url: URL });
      expect(form.error()).toBe('shopHours.errors.times');
    }
    form.changeDay(1, { closed: true });
    expect(form.invalid()).toBe(false);
  });

  it('preserves unsaved hours if saving fails', () => {
    load();
    form.changeDay(1, { openTime: '11:00' });
    form.save();
    http.expectOne({ method: 'PUT', url: URL }).flush(null, { status: 500, statusText: 'Error' });
    expect(form.days()[0].openTime).toBe('11:00');
    expect(form.error()).toBe('shopHours.errors.save');
    expect(form.busy()).toBe(false);
  });

  it('adds and removes a holiday independently of unsaved weekly edits', () => {
    load();
    form.changeDay(1, { openTime: '10:00' });
    form.date.set(DATE);
    form.reason.set('  Holiday  ');
    form.addDate();
    const req = http.expectOne({ method: 'POST', url: `${URL}/closed-dates` });
    expect(req.request.body).toEqual({ closedDate: DATE, reason: 'Holiday' });
    req.flush(req.request.body, { status: 201, statusText: 'Created' });
    expect(form.date()).toBe('');
    expect(form.reason()).toBe('');
    expect(form.dates()[0].closedDate).toBe(DATE);
    form.removeDate(DATE);
    http
      .expectOne({ method: 'DELETE', url: `${URL}/closed-dates/${DATE}` })
      .flush(null, { status: 204, statusText: 'No Content' });
    expect(form.dates()).toEqual([]);
    expect(form.days()[0].openTime).toBe('10:00');
  });

  it('rejects past, duplicate and overlong holiday input', () => {
    load();
    form.date.set('2000-01-01');
    form.addDate();
    expect(form.error()).toBe('shopHours.errors.date');
    form.date.set(DATE);
    form.reason.set('x'.repeat(256));
    form.addDate();
    expect(form.error()).toBe('shopHours.errors.reason');
    form.reason.set('');
    form.dates.set([{ closedDate: DATE, reason: null }]);
    form.addDate();
    expect(form.error()).toBe('shopHours.errors.duplicate');
    http.expectNone({ method: 'POST', url: `${URL}/closed-dates` });
  });

  it('handles a concurrent duplicate and failed holiday removal without losing inputs', () => {
    load();
    form.date.set(DATE);
    form.addDate();
    http
      .expectOne({ method: 'POST', url: `${URL}/closed-dates` })
      .flush(null, { status: 409, statusText: 'Conflict' });
    expect(form.error()).toBe('shopHours.errors.duplicate');
    expect(form.date()).toBe(DATE);
    form.addDate();
    http
      .expectOne({ method: 'POST', url: `${URL}/closed-dates` })
      .flush(null, { status: 500, statusText: 'Error' });
    expect(form.error()).toBe('shopHours.errors.add');
    form.dates.set([{ closedDate: DATE, reason: null }]);
    form.removeDate(DATE);
    http
      .expectOne({ method: 'DELETE', url: `${URL}/closed-dates/${DATE}` })
      .flush(null, { status: 500, statusText: 'Error' });
    expect(form.error()).toBe('shopHours.errors.remove');
    expect(form.dates()).toHaveLength(1);
  });

  it('does not send modifications before load completes', () => {
    form.save();
    form.addDate();
    form.removeDate(DATE);
    form.load();
    load();
    expect(shopToday()).toMatch(/^\d{4}-\d{2}-\d{2}$/);
  });
});
