import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { Observable, of, throwError } from 'rxjs';
import { ActiveBarber, EmployeeApiClient } from '../../employees/services/employee-api-client';
import { SlotApiService } from '../slots/slot-api.service';
import { BookingPage } from './booking-page';

const leo: ActiveBarber = {
  barberId: 'b-1',
  firstName: 'Leo',
  lastName: 'Tremblay',
  bio: 'Fades and beard work',
  profilePhotoUrl: null,
  serviceIds: ['s-1'],
};
const mia: ActiveBarber = {
  ...leo,
  barberId: 'b-2',
  firstName: 'Mia',
  lastName: 'Roy',
  serviceIds: ['s-2'],
};

describe('BookingPage', () => {
  let api: { getActiveBarbers: ReturnType<typeof vi.fn> };
  let slots: { getFreeSlots: ReturnType<typeof vi.fn> };

  async function open(
    url: string,
    answer: (serviceId: string) => Observable<ActiveBarber[]> = () => of([leo]),
  ) {
    api = { getActiveBarbers: vi.fn(answer) };
    slots = {
      getFreeSlots: vi.fn(() =>
        of({ date: '', serviceId: 's-1', serviceName: 'Haircut', durationMinutes: 30, slots: [] }),
      ),
    };
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        provideRouter([{ path: 'book', component: BookingPage }]),
        { provide: EmployeeApiClient, useValue: api },
        { provide: SlotApiService, useValue: slots },
      ],
    });
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl(url);
    return harness;
  }

  const radios = (h: RouterTestingHarness) =>
    h.routeNativeElement!.querySelectorAll<HTMLInputElement>('input[type="radio"]');
  const continueButton = (h: RouterTestingHarness) =>
    h.routeNativeElement!.querySelector('button.btn-primary') as HTMLButtonElement;

  it('asks for a service first when none was chosen', async () => {
    const harness = await open('/book');
    expect(api.getActiveBarbers).not.toHaveBeenCalled();
    expect(harness.routeNativeElement!.textContent).toContain('booking.noService');
  });

  it('shows only barbers for the chosen service, plus No preference', async () => {
    const harness = await open('/book?serviceId=s-1');
    expect(api.getActiveBarbers).toHaveBeenCalledWith('s-1');
    expect(radios(harness).length).toBe(2);
    expect(harness.routeNativeElement!.textContent).toContain('Leo Tremblay');
  });

  it('puts the chosen barber in the URL for the next step', async () => {
    const harness = await open('/book?serviceId=s-1');
    expect(continueButton(harness).disabled).toBe(true);

    radios(harness)[0].click();
    await harness.fixture.whenStable();
    expect(continueButton(harness).disabled).toBe(false);
    continueButton(harness).click();
    await harness.fixture.whenStable();

    expect(TestBed.inject(Router).url).toBe('/book?serviceId=s-1&barberId=any');
    expect(api.getActiveBarbers).toHaveBeenCalledTimes(1); // adding barberId does not reload
  });

  it('opens step 3 for a barber from the URL, and Change barber goes back with them selected', async () => {
    const harness = await open('/book?serviceId=s-1&barberId=b-1&date=2099-01-05');
    expect(harness.routeNativeElement!.querySelector('app-booking-time-step')).not.toBeNull();
    expect(slots.getFreeSlots).toHaveBeenCalledWith('s-1', 'b-1', '2099-01-05');
    expect(radios(harness).length).toBe(0);

    const change = [...harness.routeNativeElement!.querySelectorAll('button')].find((b) =>
      b.textContent.includes('booking.changeBarber'),
    )!;
    change.click();
    await harness.fixture.whenStable();

    expect(TestBed.inject(Router).url).toBe('/book?serviceId=s-1');
    expect(radios(harness)[1].checked).toBe(true);
    expect(continueButton(harness).disabled).toBe(false);
  });

  it('moves focus to the date on Continue, and back to the chosen barber on Change barber', async () => {
    const harness = await open('/book?serviceId=s-1');
    document.body.appendChild(harness.fixture.nativeElement);
    radios(harness)[1].click();
    await harness.fixture.whenStable();

    continueButton(harness).click();
    await harness.fixture.whenStable();
    expect(document.activeElement?.id).toBe('booking-date');

    const change = [...harness.routeNativeElement!.querySelectorAll('button')].find((b) =>
      b.textContent.includes('booking.changeBarber'),
    )!;
    change.click();
    await harness.fixture.whenStable();
    expect(document.activeElement).toBe(radios(harness)[1]);
    harness.fixture.nativeElement.remove();
  });

  it('opens step 3 for every barber with No preference', async () => {
    const harness = await open('/book?serviceId=s-1&barberId=any');
    expect(harness.routeNativeElement!.querySelector('app-booking-time-step')).not.toBeNull();
    expect(slots.getFreeSlots.mock.calls[0][1]).toBeNull();
  });

  it('stays on step 2 for No preference when no barber offers the service', async () => {
    const harness = await open('/book?serviceId=s-1&barberId=any', () => of([]));
    expect(harness.routeNativeElement!.querySelector('app-booking-time-step')).toBeNull();
    expect(harness.routeNativeElement!.textContent).toContain('booking.noBarberForService');
  });

  it('drops a stale barberId that is not in the list', async () => {
    const harness = await open('/book?serviceId=s-1&barberId=someone-who-left');
    await harness.fixture.whenStable();

    expect([...radios(harness)].some((r) => r.checked)).toBe(false);
    expect(continueButton(harness).disabled).toBe(true);
    expect(TestBed.inject(Router).url).toBe('/book?serviceId=s-1');
  });

  it('reloads the barbers when only the service in the URL changes', async () => {
    const harness = await open('/book?serviceId=s-1&barberId=b-1', (id) =>
      of(id === 's-1' ? [leo] : [mia]),
    );

    await harness.navigateByUrl('/book?serviceId=s-2&barberId=b-1');
    await harness.fixture.whenStable();

    expect(api.getActiveBarbers).toHaveBeenLastCalledWith('s-2');
    expect(harness.routeNativeElement!.textContent).toContain('Mia Roy');
    expect(harness.routeNativeElement!.textContent).not.toContain('Leo Tremblay');
    expect(TestBed.inject(Router).url).toBe('/book?serviceId=s-2'); // Leo does not do s-2
  });

  it('shows an error with a Try again button that reloads', async () => {
    let calls = 0;
    const harness = await open('/book?serviceId=s-1', () =>
      calls++ === 0 ? throwError(() => new Error('down')) : of([leo]),
    );
    expect(harness.routeNativeElement!.textContent).toContain('barbers.loadError');

    (harness.routeNativeElement!.querySelector('button.retry') as HTMLButtonElement).click();
    await harness.fixture.whenStable();

    expect(api.getActiveBarbers).toHaveBeenCalledTimes(2);
    expect(radios(harness).length).toBe(2);
  });
});
