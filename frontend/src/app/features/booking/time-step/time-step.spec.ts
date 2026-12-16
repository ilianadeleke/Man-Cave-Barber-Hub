import { registerLocaleData } from '@angular/common';
import localeEnCa from '@angular/common/locales/en-CA';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { Observable, of, throwError } from 'rxjs';
import { shopToday } from '../../barber/availability/availability.models';
import { SlotApiService } from '../slots/slot-api.service';
import { NO_PREFERENCE, Slot, SlotsResponse, addDays } from '../slots/slot.models';
import { TimeStep } from './time-step';

const today = shopToday();
const tomorrow = addDays(today, 1);

const slot = (barberId: string, barberName: string, startTime: string, endTime: string): Slot => ({
  barberId,
  barberName,
  startTime,
  endTime,
});
const response = (date: string, slots: Slot[]): SlotsResponse => ({
  date,
  serviceId: 's-1',
  serviceName: 'Haircut',
  durationMinutes: 30,
  slots,
});
const samTen = slot('sam', 'Sam Fade', '10:00', '10:30');
const samTenThirty = slot('sam', 'Sam Fade', '10:30', '11:00');
const leaTen = slot('lea', 'Léa Curl', '10:00', '10:30');

let barberId = 'sam';

@Component({
  imports: [TimeStep],
  template: `<app-booking-time-step serviceId="s-1" [barberId]="barberId" />`,
})
class Host {
  readonly barberId = barberId;
}

describe('TimeStep', () => {
  let getFreeSlots: ReturnType<typeof vi.fn>;

  beforeAll(() => registerLocaleData(localeEnCa));

  async function open(
    url: string,
    answer: (date: string) => Observable<SlotsResponse>,
    barber = 'sam',
  ): Promise<RouterTestingHarness> {
    localStorage.clear();
    barberId = barber;
    getFreeSlots = vi.fn((_service: string, _barber: string | null, date: string) => answer(date));
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        provideRouter([{ path: 'book', component: Host }]),
        { provide: SlotApiService, useValue: { getFreeSlots } },
      ],
    });
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl(url);
    await harness.fixture.whenStable();
    return harness;
  }

  const page = (h: RouterTestingHarness) => h.routeNativeElement!;
  const times = (h: RouterTestingHarness) =>
    // Angular's time format uses a narrow no-break space before a.m./p.m.
    [...page(h).querySelectorAll('.time span')].map((el) =>
      el.textContent.replace(/\s+/g, ' ').trim(),
    );
  const radios = (h: RouterTestingHarness) =>
    page(h).querySelectorAll<HTMLInputElement>('input[type="radio"]');
  const button = (h: RouterTestingHarness, key: string) =>
    [...page(h).querySelectorAll<HTMLButtonElement>('button')].find((b) =>
      b.textContent.includes(key),
    )!;

  it('shows today’s free times for the chosen barber', async () => {
    const h = await open('/book', (date) => of(response(date, [samTen, samTenThirty])));

    expect(getFreeSlots).toHaveBeenCalledWith('s-1', 'sam', today);
    expect(times(h)).toEqual(['10:00 a.m.', '10:30 a.m.']);
    expect(page(h).querySelector('.group-name')).toBeNull(); // one barber: no name headings
    expect(page(h).querySelector<HTMLInputElement>('#booking-date')!.value).toBe(today);
  });

  it('groups the times by barber, with their names, for No preference', async () => {
    const h = await open('/book', (date) => of(response(date, [samTen, leaTen])), NO_PREFERENCE);

    expect(getFreeSlots).toHaveBeenCalledWith('s-1', null, today);
    const names = [...page(h).querySelectorAll('.group-name')].map((el) => el.textContent.trim());
    expect(names).toEqual(['Léa Curl', 'Sam Fade']);
    expect(radios(h)[0].getAttribute('aria-label')).toBe('booking.slotWith');
  });

  it('says when a day has no free times and moves to the next day', async () => {
    const h = await open('/book', (date) =>
      of(response(date, date === today ? [] : [samTenThirty])),
    );
    expect(page(h).textContent).toContain('booking.noSlots');

    button(h, 'booking.nextDay').click();
    await h.fixture.whenStable();

    expect(getFreeSlots).toHaveBeenLastCalledWith('s-1', 'sam', tomorrow);
    expect(times(h)).toEqual(['10:30 a.m.']);
    expect(TestBed.inject(Router).url).toBe(`/book?date=${tomorrow}`);
  });

  it('does not go before today', async () => {
    const h = await open('/book', (date) => of(response(date, [samTen])));
    expect(button(h, 'booking.previousDay').disabled).toBe(true);

    const input = page(h).querySelector<HTMLInputElement>('#booking-date')!;
    input.value = addDays(today, -3);
    input.dispatchEvent(new Event('change'));
    await h.fixture.whenStable();

    expect(input.value).toBe(today);
    expect(getFreeSlots).toHaveBeenCalledTimes(1);
  });

  it('opens on the date from the URL', async () => {
    await open(`/book?date=${tomorrow}`, (date) => of(response(date, [samTen])));
    expect(getFreeSlots).toHaveBeenCalledWith('s-1', 'sam', tomorrow);
  });

  it('shows a summary once a time is picked, and Continue puts it in the URL', async () => {
    const h = await open('/book', (date) => of(response(date, [samTen, samTenThirty])));
    const continueButton = button(h, 'booking.continue');
    expect(continueButton.disabled).toBe(true);
    expect(page(h).querySelector('.summary')).toBeNull();

    radios(h)[1].click();
    await h.fixture.whenStable();
    expect(page(h).querySelector('.summary')?.textContent).toContain('booking.summary');
    expect(continueButton.disabled).toBe(false);

    continueButton.click();
    await h.fixture.whenStable();
    expect(TestBed.inject(Router).url).toBe(`/book?date=${today}&time=10:30&slotBarberId=sam`);
  });

  it('keeps the time picked before when coming back to the step', async () => {
    const h = await open(`/book?date=${tomorrow}&time=10:30&slotBarberId=sam`, (date) =>
      of(response(date, [samTen, samTenThirty])),
    );

    expect(radios(h)[1].checked).toBe(true);
    expect(button(h, 'booking.continue').disabled).toBe(false);
  });

  it('shows an error with Try again when the slots cannot be loaded', async () => {
    let calls = 0;
    const h = await open('/book', (date) =>
      calls++ === 0 ? throwError(() => new Error('down')) : of(response(date, [samTen])),
    );
    expect(page(h).querySelector('[role="alert"]')?.textContent).toContain('booking.slotsError');

    button(h, 'booking.retry').click();
    await h.fixture.whenStable();

    expect(getFreeSlots).toHaveBeenCalledTimes(2);
    expect(times(h)).toEqual(['10:00 a.m.']);
  });
});
