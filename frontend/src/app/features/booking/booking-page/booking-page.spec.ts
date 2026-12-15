import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { of } from 'rxjs';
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

describe('BookingPage', () => {
  let api: { getActiveBarbers: ReturnType<typeof vi.fn> };

  async function open(url: string) {
    api = { getActiveBarbers: vi.fn(() => of([leo])) };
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

  it('asks for a service first when none was chosen', async () => {
    const harness = await open('/book');
    expect(api.getActiveBarbers).not.toHaveBeenCalled();
    expect(harness.routeNativeElement!.textContent).toContain('booking.noService');
  });

  it('shows only barbers for the chosen service, plus No preference', async () => {
    const harness = await open('/book?serviceId=s-1');
    expect(api.getActiveBarbers).toHaveBeenCalledWith('s-1');
    expect(harness.routeNativeElement!.querySelectorAll('input[type="radio"]').length).toBe(2);
    expect(harness.routeNativeElement!.textContent).toContain('Leo Tremblay');
  });

  it('puts the chosen barber in the URL for the next step', async () => {
    const harness = await open('/book?serviceId=s-1');
    const el = harness.routeNativeElement!;
    const continueBtn = el.querySelector('button.btn-primary') as HTMLButtonElement;
    expect(continueBtn.disabled).toBe(true);

    (el.querySelectorAll('input[type="radio"]')[0] as HTMLInputElement).click();
    await harness.fixture.whenStable();
    expect(continueBtn.disabled).toBe(false);
    continueBtn.click();
    await harness.fixture.whenStable();

    expect(TestBed.inject(Router).url).toBe('/book?serviceId=s-1&barberId=any');
  });
});
