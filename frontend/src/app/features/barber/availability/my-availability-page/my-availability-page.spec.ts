import { registerLocaleData } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import localeEnCa from '@angular/common/locales/en-CA';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { Availability, ShopDay, TimeOff, WorkingDay } from '../availability.models';
import { MyAvailabilityPage } from './my-availability-page';

const ME = '/api/v1/barbers/me';
const SHOP = '/api/v1/shop-hours';

const shopWeek: ShopDay[] = [
  ...[1, 2, 3, 4, 5].map((dayOfWeek) => ({
    dayOfWeek,
    openTime: '10:00:00',
    closeTime: '19:00:00',
    closed: false,
  })),
  { dayOfWeek: 6, openTime: '10:00:00', closeTime: '18:00:00', closed: false },
  { dayOfWeek: 7, openTime: null, closeTime: null, closed: true },
];

function workDay(dayOfWeek: number, changes: Partial<WorkingDay> = {}): WorkingDay {
  return {
    dayOfWeek,
    working: true,
    startTime: '10:00:00',
    endTime: '18:00:00',
    breakStart: null,
    breakEnd: null,
    ...changes,
  };
}

function offDay(dayOfWeek: number): WorkingDay {
  return {
    dayOfWeek,
    working: false,
    startTime: null,
    endTime: null,
    breakStart: null,
    breakEnd: null,
  };
}

const dentist: TimeOff = {
  timeOffId: 't1',
  startDate: '2099-11-12',
  endDate: '2099-11-12',
  fullDay: true,
  startTime: null,
  endTime: null,
  reason: 'Dentist',
};

const holidays: TimeOff = {
  timeOffId: 't2',
  startDate: '2099-12-24',
  endDate: '2099-12-26',
  fullDay: true,
  startTime: null,
  endTime: null,
  reason: null,
};

function availability(changes: Partial<Availability> = {}): Availability {
  return {
    barberId: 'b1',
    weeklyHours: [
      workDay(1, { breakStart: '13:00:00', breakEnd: '13:30:00' }),
      workDay(2),
      offDay(3),
      workDay(4, { startTime: '12:00:00' }),
      workDay(5),
      workDay(6),
      offDay(7),
    ],
    timeOff: [dentist],
    ...changes,
  };
}

describe('MyAvailabilityPage', () => {
  let fixture: ComponentFixture<MyAvailabilityPage>;
  let page: MyAvailabilityPage;
  let http: HttpTestingController;
  const el = () => fixture.nativeElement as HTMLElement;
  const text = () => el().textContent;
  const saveButton = () =>
    el().querySelector<HTMLButtonElement>('app-section-heading .btn-primary')!;

  beforeAll(() => registerLocaleData(localeEnCa));

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MyAvailabilityPage],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideTranslateService()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(MyAvailabilityPage);
    page = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => {
    vi.useRealTimers();
    http.verify();
  });

  function load(body: Availability = availability(), shop: ShopDay[] = shopWeek) {
    http.expectOne({ method: 'GET', url: `${ME}/availability` }).flush(body);
    http.expectOne({ method: 'GET', url: SHOP }).flush({ weeklyHours: shop, closedDates: [] });
    fixture.detectChanges();
  }

  function type(selector: string, value: string) {
    const input = el().querySelector<HTMLInputElement | HTMLSelectElement>(selector)!;
    input.value = value;
    input.dispatchEvent(new Event('input'));
    input.dispatchEvent(new Event('change'));
    fixture.detectChanges();
  }

  it('shows the loading state, then every day with its hours and breaks', () => {
    expect(text()).toContain('availability.loading');
    load();

    expect(el().querySelectorAll('.day')).toHaveLength(7);
    expect(el().querySelector<HTMLSelectElement>('#start-1')!.value).toBe('10:00');
    expect(el().querySelector<HTMLSelectElement>('#start-4')!.value).toBe('12:00');
    expect(el().querySelectorAll('.break-chip')).toHaveLength(1);
    expect(el().querySelector<HTMLInputElement>('#works-3')!.checked).toBe(false);
    expect(text()).toContain('availability.dayOff');
    expect(text()).toContain('availability.addBreak');
  });

  it('summarises the shop hours by grouping days with the same hours', () => {
    load();
    expect(page.shopGroups()).toEqual([
      { from: 1, to: 5, hours: '10:00–19:00' },
      { from: 6, to: 6, hours: '10:00–18:00' },
      { from: 7, to: 7, hours: null },
    ]);
    expect(el().querySelectorAll('.shop-group')).toHaveLength(3);
    expect(text()).toContain('availability.weekly.closed');
  });

  it('lists upcoming time off with dates, full-day label and reason', () => {
    load(
      availability({
        timeOff: [
          dentist,
          holidays,
          {
            ...dentist,
            timeOffId: 't3',
            fullDay: false,
            startTime: '14:00:00',
            endTime: '16:00:00',
            reason: null,
          },
        ],
      }),
    );
    const items = el().querySelectorAll('.time-off-item');
    expect(items).toHaveLength(3);
    expect(items[0].textContent).toContain('Nov 12');
    expect(items[0].textContent).toContain('availability.timeOff.fullDay');
    expect(items[0].textContent).toContain('Dentist');
    expect(items[1].textContent).toContain('Dec 24 – Dec 26');
    expect(items[1].textContent).toContain('availability.timeOff.fullDays');
    expect(items[2].textContent).toContain('14:00–16:00');
  });

  it('shows an empty state when there is no time off', () => {
    load(availability({ timeOff: [] }));
    expect(text()).toContain('availability.timeOff.empty');
  });

  it('shows a retry button when loading fails', () => {
    http.expectOne(`${ME}/availability`).flush(null, { status: 500, statusText: 'Error' });
    expect(http.expectOne(SHOP).cancelled).toBe(true);
    fixture.detectChanges();
    expect(text()).toContain('availability.errors.load');
    expect(saveButton().disabled).toBe(true);

    el().querySelector<HTMLButtonElement>('.load-error .btn')!.click();
    load();
    expect(page.loadError()).toBeNull();
  });

  it('marks Saturday in error when it ends after the shop closes and blocks saving', () => {
    load();
    type('#end-6', '19:00');

    const saturday = el().querySelectorAll('.day')[5];
    expect(saturday.classList).toContain('has-error');
    expect(saturday.textContent).toContain('availability.errors.closesAt');
    expect(el().querySelector('#end-6')!.getAttribute('aria-invalid')).toBe('true');
    expect(el().querySelector('#start-6')!.getAttribute('aria-invalid')).toBeNull();
    expect(saveButton().disabled).toBe(true);
    page.save();
    http.expectNone(`${ME}/availability/check`);
  });

  it('marks both times when the shop is closed that day', () => {
    load();
    const sunday = el().querySelector<HTMLInputElement>('#works-7')!;
    sunday.click();
    fixture.detectChanges();

    expect(page.days()[6]).toMatchObject({ working: true, startTime: null, endTime: null });
    type('#start-7', '10:00');
    type('#end-7', '15:00');
    expect(el().querySelectorAll('.day')[6].textContent).toContain(
      'availability.errors.shopClosed',
    );
    expect(el().querySelector('#start-7')!.getAttribute('aria-invalid')).toBe('true');
    expect(el().querySelector('#end-7')!.getAttribute('aria-invalid')).toBe('true');
  });

  it('fills the shop hours when a day off is turned on', () => {
    load();
    el().querySelector<HTMLInputElement>('#works-3')!.click();
    fixture.detectChanges();
    expect(page.days()[2]).toMatchObject({ working: true, startTime: '10:00', endTime: '19:00' });
  });

  it('adds, edits and removes a break', () => {
    load();
    el().querySelectorAll<HTMLButtonElement>('.link-button')[0].click();
    fixture.detectChanges();
    expect(page.days()[1]).toMatchObject({ breakStart: '13:00', breakEnd: '13:30' });

    const breakEnd = el().querySelectorAll('.break-chip')[1].querySelectorAll('select')[1];
    breakEnd.value = '12:00';
    breakEnd.dispatchEvent(new Event('change'));
    fixture.detectChanges();
    expect(el().querySelectorAll('.break-chip')[1].classList).toContain('invalid');

    el().querySelectorAll<HTMLButtonElement>('.chip-remove')[1].click();
    fixture.detectChanges();
    expect(page.days()[1]).toMatchObject({ breakStart: null, breakEnd: null });
  });

  it('checks for affected bookings, saves the week and shows the saved message', () => {
    vi.useFakeTimers();
    load();
    el().querySelector<HTMLInputElement>('#works-5')!.click();
    fixture.detectChanges();
    saveButton().click();

    const check = http.expectOne({ method: 'POST', url: `${ME}/availability/check` });
    expect(check.request.body.days).toHaveLength(7);
    expect(check.request.body.days[4]).toEqual(offDay(5));
    expect(check.request.body.days[0].startTime).toBe('10:00');
    check.flush({ affectedAppointments: 0 });

    const put = http.expectOne({ method: 'PUT', url: `${ME}/availability` });
    expect(put.request.body).toEqual(check.request.body);
    put.flush(availability());
    fixture.detectChanges();

    expect(el().querySelector('.toast')!.textContent).toContain('availability.saved');
    expect(page.saving()).toBe(false);
    vi.advanceTimersByTime(4000);
    fixture.detectChanges();
    expect(el().querySelector('.toast')).toBeNull();
  });

  it('asks for confirmation when the change removes hours with bookings', () => {
    load();
    saveButton().click();
    http.expectOne(`${ME}/availability/check`).flush({ affectedAppointments: 3 });
    fixture.detectChanges();

    const dialog = el().querySelector('[role="alertdialog"]')!;
    expect(dialog.textContent).toContain('availability.confirm.messageOther');
    expect(document.activeElement?.textContent).toContain('common.cancel');
    http.expectNone(`${ME}/availability`);

    dialog.querySelector<HTMLButtonElement>('.btn-primary')!.click();
    http.expectOne({ method: 'PUT', url: `${ME}/availability` }).flush(availability());
    fixture.detectChanges();
    expect(el().querySelector('[role="alertdialog"]')).toBeNull();
  });

  it('keeps the week unsaved when the confirmation is cancelled', () => {
    load();
    saveButton().click();
    http.expectOne(`${ME}/availability/check`).flush({ affectedAppointments: 1 });
    fixture.detectChanges();
    expect(text()).toContain('availability.confirm.messageOne');

    el()
      .querySelector('[role="alertdialog"]')!
      .dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
    fixture.detectChanges();
    expect(page.confirmCount()).toBeNull();
    http.expectNone(`${ME}/availability`);
  });

  it('shows the server message when the week is rejected', () => {
    load();
    saveButton().click();
    http.expectOne(`${ME}/availability/check`).flush({ affectedAppointments: 0 });
    http
      .expectOne({ method: 'PUT', url: `${ME}/availability` })
      .flush(
        { message: 'On Saturday, the shop is open from 10:00 to 18:00.' },
        { status: 400, statusText: 'Bad Request' },
      );
    fixture.detectChanges();
    expect(text()).toContain('On Saturday, the shop is open from 10:00 to 18:00.');

    type('#start-1', '11:00');
    expect(page.saveError()).toBeNull();
  });

  it('shows a generic message when the check fails', () => {
    load();
    saveButton().click();
    http.expectOne(`${ME}/availability/check`).flush(null, { status: 503, statusText: 'Down' });
    fixture.detectChanges();
    expect(text()).toContain('availability.errors.save');
    expect(page.saving()).toBe(false);
  });

  it('adds time off from the dialog and keeps the list sorted', () => {
    load(availability({ timeOff: [holidays] }));
    el().querySelector<HTMLButtonElement>('.add-time-off')!.click();
    fixture.detectChanges();
    expect(el().querySelector('app-time-off-dialog')).not.toBeNull();

    page.timeOffAdded(dentist);
    fixture.detectChanges();
    expect(el().querySelector('app-time-off-dialog')).toBeNull();
    expect(page.timeOff().map((item) => item.timeOffId)).toEqual(['t1', 't2']);
    expect(text()).toContain('availability.timeOff.added');
    expect(document.activeElement?.classList).toContain('add-time-off');
  });

  it('closes the dialog when cancelled', () => {
    load();
    page.openTimeOff();
    fixture.detectChanges();
    page.closeTimeOff();
    fixture.detectChanges();
    expect(el().querySelector('app-time-off-dialog')).toBeNull();
  });

  it('removes time off', () => {
    load();
    el().querySelector<HTMLButtonElement>('.time-off-item .remove')!.click();
    page.removeTimeOff('t1');
    http.expectOne({ method: 'DELETE', url: `${ME}/time-off/t1` }).flush(null);
    fixture.detectChanges();
    expect(page.timeOff()).toEqual([]);
    expect(text()).toContain('availability.timeOff.removed');
  });

  it('shows an error when time off cannot be removed', () => {
    load();
    page.removeTimeOff('t1');
    http.expectOne(`${ME}/time-off/t1`).flush(null, { status: 500, statusText: 'Error' });
    fixture.detectChanges();
    expect(text()).toContain('availability.timeOff.errors.remove');
    expect(page.timeOff()).toHaveLength(1);
  });
});
