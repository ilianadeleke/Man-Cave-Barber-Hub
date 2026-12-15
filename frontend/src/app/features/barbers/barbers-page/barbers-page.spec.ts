import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { of } from 'rxjs';
import { EmployeeApiClient } from '../../employees/services/employee-api-client';
import { BarbersPage } from './barbers-page';

describe('BarbersPage', () => {
  it('shows a card per active barber, with initials when there is no photo', async () => {
    TestBed.configureTestingModule({
      imports: [BarbersPage],
      providers: [
        provideTranslateService(),
        provideRouter([]),
        {
          provide: EmployeeApiClient,
          useValue: {
            getActiveBarbers: () =>
              of([
                {
                  barberId: 'b-1',
                  firstName: 'Leo',
                  lastName: 'Tremblay',
                  bio: 'Fades',
                  profilePhotoUrl: null,
                  serviceIds: [],
                },
                {
                  barberId: 'b-2',
                  firstName: 'Sam',
                  lastName: 'Roy',
                  bio: null,
                  profilePhotoUrl: 'https://example.com/sam.jpg',
                  serviceIds: [],
                },
              ]),
          },
        },
      ],
    });
    const fixture = TestBed.createComponent(BarbersPage);
    await fixture.whenStable();
    const el: HTMLElement = fixture.nativeElement;

    expect(el.querySelectorAll('app-barber-card').length).toBe(2);
    expect(el.querySelector('.placeholder')!.textContent).toContain('LT');
    expect(el.querySelector('img')!.getAttribute('alt')).toBe('Sam Roy');
  });
});
