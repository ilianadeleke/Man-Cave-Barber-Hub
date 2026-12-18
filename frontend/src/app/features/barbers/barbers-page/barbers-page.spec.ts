import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { provideTranslateService, TranslateService } from '@ngx-translate/core';
import { Observable, of, throwError } from 'rxjs';
import { UserRole } from '../../../core/auth/authorization.config';
import { mockAuthorizationUser } from '../../../core/auth/authorization-test-support';
import { ActiveBarber, EmployeeApiClient } from '../../employees/services/employee-api-client';
import { BarbersPage } from './barbers-page';

const leo: ActiveBarber = {
  barberId: 'b-1',
  firstName: 'Leo',
  lastName: 'Tremblay',
  bio: 'Fades',
  profilePhotoUrl: null,
  serviceIds: [],
};
const sam: ActiveBarber = {
  barberId: 'b-2',
  firstName: 'Sam',
  lastName: 'Roy',
  bio: null,
  profilePhotoUrl: 'https://example.com/sam.jpg',
  serviceIds: [],
};

describe('BarbersPage', () => {
  async function render(responses: Observable<ActiveBarber[]>[], role: UserRole | null = null) {
    const getActiveBarbers = vi.fn(() => responses.shift() ?? of([]));
    TestBed.configureTestingModule({
      imports: [BarbersPage],
      providers: [
        provideTranslateService(),
        provideRouter([]),
        { provide: EmployeeApiClient, useValue: { getActiveBarbers } },
        { provide: AuthService, useValue: mockAuthorizationUser(role) },
      ],
    });
    const translate = TestBed.inject(TranslateService);
    translate.setTranslation('en', { images: { alt: 'Photo of {{name}}' } });
    translate.use('en');
    const fixture = TestBed.createComponent(BarbersPage);
    await fixture.whenStable();
    return { fixture, el: fixture.nativeElement as HTMLElement, getActiveBarbers };
  }

  it('shows a card per active barber, with initials when there is no photo', async () => {
    const { el } = await render([of([leo, sam])]);

    expect(el.querySelectorAll('app-barber-card').length).toBe(2);
    expect(el.querySelector('.placeholder')!.textContent).toContain('LT');
    expect(el.querySelector('img')!.getAttribute('alt')).toBe('Photo of Sam Roy');
  });

  it('sends visitors to Services to start a booking', async () => {
    const { el } = await render([of([leo])]);
    expect(el.querySelector('a.book')!.getAttribute('href')).toBe('/services');
  });

  it('hides the booking link for admins and barbers', async () => {
    const { el } = await render([of([leo])], 'ADMIN');
    expect(el.querySelector('a.book')).toBeNull();
  });

  it('shows an error with a Try again button that reloads', async () => {
    const { fixture, el, getActiveBarbers } = await render([
      throwError(() => new Error('down')),
      of([leo]),
    ]);
    expect(el.querySelector('[role="alert"]')!.textContent).toContain('barbers.loadError');

    (el.querySelector('button.retry') as HTMLButtonElement).click();
    await fixture.whenStable();

    expect(getActiveBarbers).toHaveBeenCalledTimes(2);
    expect(el.querySelector('[role="alert"]')).toBeNull();
    expect(el.querySelectorAll('app-barber-card').length).toBe(1);
  });
});
