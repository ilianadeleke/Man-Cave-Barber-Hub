import { HttpErrorResponse } from '@angular/common/http';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { of, throwError } from 'rxjs';
import { TaxRatesService } from '../../../core/billing/tax-rates.service';
import { BarberService } from '../../../core/catalog/catalog.models';
import { CatalogService } from '../../../core/catalog/catalog.service';
import { shopToday } from '../../barber/availability/availability.models';
import { ActiveBarber, EmployeeApiClient } from '../../employees/services/employee-api-client';
import { SlotApiService } from '../slots/slot-api.service';
import { AppointmentRequest, WeekSlots, addDays, mondayOf } from '../slots/slot.models';
import { BookingPage } from './booking-page';

const service = (serviceId: string, name: string, price: number): BarberService => ({
  serviceId,
  name,
  description: '',
  category: 'HAIRCUT',
  durationMinutes: 30,
  price,
  active: true,
});
const haircut = service('s-1', 'Haircut', 35);
const beard = service('s-2', 'Beard trim', 25);

const barber = (barberId: string, firstName: string, serviceIds: string[]): ActiveBarber => ({
  barberId,
  firstName,
  lastName: 'Fade',
  bio: null,
  profilePhotoUrl: null,
  serviceIds,
});
const sam = barber('sam', 'Sam', ['s-1', 's-2']);
const leo = barber('leo', 'Leo', ['s-1']);

// Next week, so no day is in the past. Tuesday: Sam 10:00-12:00 (10:30 taken), Leo 13:00-14:00.
const monday = addDays(mondayOf(shopToday()), 7);
const tuesday = addDays(monday, 1);

function week(serviceId: string, from: string): WeekSlots {
  const days = Array.from({ length: 7 }, (_, i) => addDays(from, i)).map((date) =>
    date === tuesday
      ? {
          date,
          workingHours: [
            { barberId: 'sam', startTime: '10:00', endTime: '12:00' },
            { barberId: 'leo', startTime: '13:00', endTime: '14:00' },
          ],
          slots: [
            { barberId: 'sam', barberName: 'Sam Fade', startTime: '10:00', endTime: '10:30' },
            { barberId: 'sam', barberName: 'Sam Fade', startTime: '11:00', endTime: '11:30' },
            { barberId: 'leo', barberName: 'Leo Fade', startTime: '13:00', endTime: '13:30' },
          ],
        }
      : { date, workingHours: [], slots: [] },
  );
  return { serviceId, serviceName: '', durationMinutes: 30, price: 0, stepMinutes: 30, days };
}

@Component({ template: '' })
class ConfirmationStub {}

describe('BookingPage', () => {
  let slots: { getWeek: ReturnType<typeof vi.fn>; book: ReturnType<typeof vi.fn> };
  let barbers: { getActiveBarbers: ReturnType<typeof vi.fn> };
  let harness: RouterTestingHarness;
  let page: BookingPage;

  async function open(url: string, book = vi.fn((r: AppointmentRequest) => of(appointment(r)))) {
    slots = {
      getWeek: vi.fn((serviceId: string, from: string) => of(week(serviceId, from))),
      book,
    };
    barbers = { getActiveBarbers: vi.fn(() => of([sam, leo])) };
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        provideRouter([
          { path: 'customer/book', component: BookingPage },
          { path: 'customer/book/confirmed/:appointmentId', component: ConfirmationStub },
        ]),
        { provide: CatalogService, useValue: { getActiveServices: () => of([haircut, beard]) } },
        { provide: EmployeeApiClient, useValue: barbers },
        { provide: SlotApiService, useValue: slots },
        {
          provide: TaxRatesService,
          useValue: { getTaxRates: () => of({ gstRate: 5, qstRate: 9.975 }) },
        },
      ],
    });
    harness = await RouterTestingHarness.create();
    page = await harness.navigateByUrl(url, BookingPage);
    await harness.fixture.whenStable();
  }

  const text = () => harness.routeNativeElement?.textContent ?? '';
  const query = () => TestBed.inject(Router).routerState.snapshot.root.queryParams;
  async function settle() {
    await harness.fixture.whenStable();
  }

  it('asks for a service first and loads no times without one', async () => {
    await open('/customer/book');
    expect(slots.getWeek).not.toHaveBeenCalled();
    expect(text()).toContain('booking.chooseServiceFirst');
    expect(page.summary().serviceName).toBeNull();
  });

  it('shows only the barbers who offer the service, plus No preference', async () => {
    await open('/customer/book?serviceId=s-2');
    expect(page.barbers().map((b) => b.barberId)).toEqual(['sam']);
    expect(harness.routeNativeElement!.querySelectorAll('input[name="barber"]')).toHaveLength(2);
  });

  it('opens on the first day with a free time and crosses out taken times', async () => {
    await open('/customer/book?serviceId=s-1&barberId=sam');
    expect(page.date()).toBeNull(); // nothing free this week
    page.nextWeek();
    await settle();
    expect(page.date()).toBe(tuesday);
    expect(page.days().map((d) => d.status)).toEqual([
      'off',
      'open',
      'off',
      'off',
      'off',
      'off',
      'off',
    ]);
    expect(page.times()?.morning.map((c) => [c.time, c.free])).toEqual([
      ['10:00', true],
      ['10:30', false],
      ['11:00', true],
      ['11:30', false],
    ]);
    expect(
      harness.routeNativeElement!.querySelector<HTMLInputElement>('input[name="time"]:disabled'),
    ).not.toBeNull();
  });

  it('fills the summary and the URL, but saves nothing before Confirm', async () => {
    await open(`/customer/book?serviceId=s-1&barberId=sam&date=${tuesday}`);
    page.chooseTime('11:00');
    await settle();

    const summary = page.summary();
    expect(summary.serviceName).toBe('Haircut');
    expect(summary.barberName).toBe('Sam Fade');
    expect(summary.date).toBe(tuesday);
    expect(summary.slot?.startTime).toBe('11:00');
    expect(summary.price).toEqual({ subtotal: 35, gst: 1.75, qst: 3.49, total: 40.24 });
    expect(query()).toMatchObject({
      serviceId: 's-1',
      barberId: 'sam',
      date: tuesday,
      time: '11:00',
    });
    expect(slots.book).not.toHaveBeenCalled();
    expect(page.canConfirm()).toBe(true);
  });

  it('keeps the barber, day and time when the service changes and the time is still free', async () => {
    await open(`/customer/book?serviceId=s-1&barberId=sam&date=${tuesday}&time=11:00`);
    expect(page.slot()?.startTime).toBe('11:00'); // restored from the URL

    page.chooseService('s-2');
    await settle();

    expect(slots.getWeek).toHaveBeenLastCalledWith('s-2', monday);
    expect(page.barberId()).toBe('sam');
    expect(page.date()).toBe(tuesday);
    expect(page.slot()?.startTime).toBe('11:00');
    expect(page.summary().serviceName).toBe('Beard trim');
  });

  it('drops a barber who doesn’t offer the new service', async () => {
    await open(`/customer/book?serviceId=s-1&barberId=leo&date=${tuesday}`);
    page.chooseService('s-2');
    await settle();
    expect(page.barberId()).toBeNull();
  });

  it('says so when a new barber isn’t free at the chosen time', async () => {
    await open(`/customer/book?serviceId=s-1&barberId=sam&date=${tuesday}&time=11:00`);
    page.chooseBarber('leo');
    await settle();
    expect(page.slot()).toBeNull();
    expect(page.timeGone()).toBe(true);
    expect(text()).toContain('booking.timeGone');
  });

  it('No preference books the barber free at that time', async () => {
    await open(`/customer/book?serviceId=s-1&date=${tuesday}`);
    page.chooseTime('13:00');
    await settle();
    expect(page.barberId()).toBe('any');
    expect(page.slot()?.barberId).toBe('leo');
    expect(query()).toMatchObject({ barberId: 'any', time: '13:00', slotBarberId: 'leo' });
  });

  it('saves the appointment on Confirm and opens the confirmation page', async () => {
    await open(`/customer/book?serviceId=s-1&barberId=sam&date=${tuesday}&time=11:00`);

    page.confirm();
    await settle();

    expect(slots.book).toHaveBeenCalledWith({
      serviceId: 's-1',
      barberId: 'sam',
      date: tuesday,
      startTime: '11:00',
    });
    expect(TestBed.inject(Router).url).toBe('/customer/book/confirmed/a-1');
  });

  it('keeps every choice when Confirm fails, so the customer can try again', async () => {
    const book = vi.fn(() => throwError(() => new HttpErrorResponse({ status: 422 })));
    await open(`/customer/book?serviceId=s-1&barberId=sam&date=${tuesday}&time=11:00`, book);

    page.confirm();
    await settle();

    expect(page.confirmState()).toEqual({
      status: 'error',
      messageKey: 'booking.errors.saveFailed',
    });
    expect([page.serviceId(), page.barberId(), page.date()]).toEqual(['s-1', 'sam', tuesday]);
    expect(page.slot()?.startTime).toBe('11:00');
    expect(TestBed.inject(Router).url).toContain('/customer/book?');
  });

  it('moves between weeks but not before this one', async () => {
    await open('/customer/book?serviceId=s-1');
    const thisMonday = mondayOf(shopToday());
    expect(page.canGoBack()).toBe(false);

    page.nextWeek();
    await settle();
    expect(slots.getWeek).toHaveBeenLastCalledWith('s-1', addDays(thisMonday, 7));
    page.previousWeek();
    page.previousWeek();
    await settle();
    expect(page.weekStart()).toBe(thisMonday);
  });

  it('clears every choice', async () => {
    await open(`/customer/book?serviceId=s-1&barberId=sam&date=${tuesday}&time=11:00`);
    page.clear();
    await settle();
    expect(page.summary().serviceName).toBeNull();
    expect(page.slot()).toBeNull();
    expect(query()).toEqual({});
  });

  it('ignores a past date in the URL', async () => {
    await open('/customer/book?serviceId=s-1&date=2020-01-06');
    expect(page.weekStart()).toBe(mondayOf(shopToday()));
  });
});

function appointment(request: AppointmentRequest) {
  return {
    appointmentId: 'a-1',
    serviceId: request.serviceId,
    serviceName: 'Haircut',
    barberId: request.barberId,
    barberName: 'Sam Fade',
    date: request.date,
    startTime: request.startTime,
    endTime: '11:30',
    durationMinutes: 30,
    price: 35,
    status: 'BOOKED' as const,
  };
}
