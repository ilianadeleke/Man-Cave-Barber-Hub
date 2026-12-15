import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { TimeOff, shopToday } from '../availability.models';
import { TimeOffDialog } from './time-off-dialog';

const ME = '/api/v1/barbers/me';
const FUTURE = '2099-03-10';

describe('TimeOffDialog', () => {
  let fixture: ComponentFixture<TimeOffDialog>;
  let dialog: TimeOffDialog;
  let http: HttpTestingController;
  let added: TimeOff[];
  let cancelled: number;
  const el = () => fixture.nativeElement as HTMLElement;
  const text = () => el().textContent;
  const addButton = () => el().querySelector<HTMLButtonElement>('.btn-primary')!;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TimeOffDialog],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideTranslateService()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(TimeOffDialog);
    dialog = fixture.componentInstance;
    added = [];
    cancelled = 0;
    dialog.added.subscribe((timeOff) => added.push(timeOff));
    dialog.cancelled.subscribe(() => cancelled++);
    fixture.detectChanges();
    await fixture.whenStable();
  });

  afterEach(() => http.verify());

  function type(selector: string, value: string) {
    const input = el().querySelector<HTMLInputElement | HTMLSelectElement>(selector)!;
    input.value = value;
    input.dispatchEvent(new Event('input'));
    input.dispatchEvent(new Event('change'));
    fixture.detectChanges();
  }

  function saved(body: Partial<TimeOff> = {}): TimeOff {
    return {
      timeOffId: 't1',
      startDate: FUTURE,
      endDate: FUTURE,
      fullDay: true,
      startTime: null,
      endTime: null,
      reason: null,
      ...body,
    };
  }

  it('starts on a full day today and focuses the start date', () => {
    expect(dialog.draft().startDate).toBe(shopToday());
    expect(dialog.draft().fullDay).toBe(true);
    expect(el().querySelector('#time-off-from')).toBeNull();
    expect(document.activeElement?.id).toBe('time-off-start');
  });

  it('checks for bookings, then adds a full-day time off with a trimmed reason', () => {
    type('#time-off-start', FUTURE);
    type('#time-off-reason', '  Dentist  ');
    expect(dialog.draft().endDate).toBe(FUTURE);
    addButton().click();

    const check = http.expectOne({ method: 'POST', url: `${ME}/time-off/check` });
    expect(check.request.body).toEqual({
      startDate: FUTURE,
      endDate: FUTURE,
      fullDay: true,
      startTime: null,
      endTime: null,
      reason: 'Dentist',
    });
    check.flush({ affectedAppointments: 0 });
    http.expectOne({ method: 'POST', url: `${ME}/time-off` }).flush(saved({ reason: 'Dentist' }));

    expect(added).toEqual([saved({ reason: 'Dentist' })]);
  });

  it('sends the hours when full day is off', () => {
    type('#time-off-start', FUTURE);
    const fullDay = el().querySelector<HTMLInputElement>('input[role="switch"]')!;
    fullDay.click();
    fixture.detectChanges();
    type('#time-off-from', '14:00');
    type('#time-off-to', '16:00');
    addButton().click();

    const check = http.expectOne(`${ME}/time-off/check`);
    expect(check.request.body).toMatchObject({
      fullDay: false,
      startTime: '14:00',
      endTime: '16:00',
    });
    check.flush({ affectedAppointments: 0 });
    http.expectOne(`${ME}/time-off`).flush(saved({ fullDay: false }));
    expect(added).toHaveLength(1);
  });

  it('warns about affected bookings before adding, then adds on the second click', () => {
    type('#time-off-start', FUTURE);
    addButton().click();
    http.expectOne(`${ME}/time-off/check`).flush({ affectedAppointments: 2 });
    fixture.detectChanges();

    expect(text()).toContain('availability.timeOff.dialog.warningOther');
    expect(addButton().textContent).toContain('availability.timeOff.dialog.addAnyway');
    expect(added).toHaveLength(0);

    addButton().click();
    http.expectOne({ method: 'POST', url: `${ME}/time-off` }).flush(saved());
    expect(added).toHaveLength(1);
  });

  it('uses the singular warning for one booking and clears it when a field changes', () => {
    type('#time-off-start', FUTURE);
    addButton().click();
    http.expectOne(`${ME}/time-off/check`).flush({ affectedAppointments: 1 });
    fixture.detectChanges();
    expect(text()).toContain('availability.timeOff.dialog.warningOne');

    type('#time-off-end', '2099-03-11');
    expect(dialog.warning()).toBeNull();
  });

  it('rejects invalid dates and hours without calling the API', () => {
    const cases: [Partial<ReturnType<TimeOffDialog['draft']>>, string][] = [
      [{ startDate: '' }, 'availability.timeOff.errors.dates'],
      [{ startDate: '2000-01-01', endDate: '2000-01-01' }, 'availability.timeOff.errors.past'],
      [{ startDate: FUTURE, endDate: '2099-03-01' }, 'availability.timeOff.errors.order'],
      [
        { startDate: FUTURE, endDate: '2099-03-11', fullDay: false },
        'availability.timeOff.errors.singleDay',
      ],
      [
        {
          startDate: FUTURE,
          endDate: FUTURE,
          fullDay: false,
          startTime: '16:00',
          endTime: '14:00',
        },
        'availability.timeOff.errors.hours',
      ],
    ];
    for (const [draft, key] of cases) {
      dialog.draft.update((current) => ({ ...current, ...draft }));
      dialog.submit();
      expect(dialog.error()).toEqual({ key });
    }
    fixture.detectChanges();
    expect(el().querySelector('#time-off-from')?.getAttribute('aria-invalid')).toBe('true');
    expect(el().querySelector('#time-off-start')?.getAttribute('aria-invalid')).toBeNull();
  });

  it('marks the date fields when a date is wrong', () => {
    dialog.draft.update((current) => ({ ...current, startDate: '2000-01-01' }));
    dialog.submit();
    fixture.detectChanges();
    expect(el().querySelector('#time-off-start')?.getAttribute('aria-invalid')).toBe('true');
    expect(text()).toContain('availability.timeOff.errors.past');
  });

  it('shows the API message when the server rejects the time off', () => {
    type('#time-off-start', FUTURE);
    addButton().click();
    http.expectOne(`${ME}/time-off/check`).flush({ affectedAppointments: 0 });
    http
      .expectOne(`${ME}/time-off`)
      .flush({ message: 'Time off cannot start in the past.' }, { status: 400, statusText: 'Bad' });
    fixture.detectChanges();

    expect(text()).toContain('Time off cannot start in the past.');
    expect(dialog.submitting()).toBe(false);
    expect(el().querySelector('#time-off-start')?.getAttribute('aria-invalid')).toBeNull();
  });

  it('shows a generic message when the check fails', () => {
    type('#time-off-start', FUTURE);
    addButton().click();
    http.expectOne(`${ME}/time-off/check`).flush(null, { status: 503, statusText: 'Down' });
    fixture.detectChanges();
    expect(text()).toContain('availability.timeOff.errors.save');
  });

  it('ignores a second submit while one is running', () => {
    type('#time-off-start', FUTURE);
    dialog.submit();
    dialog.submit();
    http.expectOne(`${ME}/time-off/check`).flush({ affectedAppointments: 0 });
    http.expectOne(`${ME}/time-off`).flush(saved());
  });

  it('closes with Cancel or Escape', () => {
    el().querySelector<HTMLButtonElement>('.btn-secondary')!.click();
    el()
      .querySelector('[role="dialog"]')!
      .dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }));
    expect(cancelled).toBe(2);
  });
});
