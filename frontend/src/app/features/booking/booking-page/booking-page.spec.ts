import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { Observable, of, throwError } from 'rxjs';
import { ActiveBarber, EmployeeApiClient } from '../../employees/services/employee-api-client';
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

  async function open(
    url: string,
    answer: (serviceId: string) => Observable<ActiveBarber[]> = () => of([leo]),
  ) {
    api = { getActiveBarbers: vi.fn(answer) };
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        provideRouter([{ path: 'book', component: BookingPage }]),
        { provide: EmployeeApiClient, useValue: api },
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

  it('keeps a barberId from the URL when that barber is in the list', async () => {
    const harness = await open('/book?serviceId=s-1&barberId=b-1');
    expect(radios(harness)[1].checked).toBe(true);
    expect(continueButton(harness).disabled).toBe(false);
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
