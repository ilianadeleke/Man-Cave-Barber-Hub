import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { Observable, of, throwError } from 'rxjs';
import { BarberService } from '../../../../core/catalog/catalog.models';
import { CatalogService } from '../../../../core/catalog/catalog.service';
import { ActiveBarber, EmployeeApiClient } from '../../../employees/services/employee-api-client';
import { HomeBarbers } from './home-barbers';

const barber = (o: Partial<ActiveBarber>): ActiveBarber => ({
  barberId: 'b',
  firstName: 'Sam',
  lastName: 'Lee',
  bio: null,
  profilePhotoUrl: null,
  serviceIds: [],
  ...o,
});

const service = (serviceId: string, name: string): BarberService => ({
  serviceId,
  name,
  description: '',
  category: 'HAIRCUT',
  durationMinutes: 30,
  price: 35,
  active: true,
  badge: null,
  priceFrom: false,
});

const SERVICES = [
  service('fade', 'Skin fade'),
  service('beard', 'Beard trim'),
  service('kids', 'Kids cut'),
];

describe('HomeBarbers', () => {
  let fixture: ComponentFixture<HomeBarbers>;
  let page: HTMLElement;
  let api: { getActiveBarbers: ReturnType<typeof vi.fn> };

  async function open(
    barbers$: Observable<ActiveBarber[]>,
    services$: Observable<BarberService[]> = of(SERVICES),
  ) {
    api = { getActiveBarbers: vi.fn().mockReturnValue(barbers$) };
    await TestBed.configureTestingModule({
      imports: [HomeBarbers],
      providers: [
        provideRouter([]),
        provideTranslateService(),
        { provide: EmployeeApiClient, useValue: api },
        { provide: CatalogService, useValue: { getActiveServices: () => services$ } },
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(HomeBarbers);
    page = fixture.nativeElement;
    await fixture.whenStable();
  }

  const texts = (selector: string) =>
    Array.from(page.querySelectorAll(selector)).map((el) => el.textContent.trim());

  it('lists the active barbers by name, with their bio and up to 2 services', async () => {
    await open(
      of([
        barber({ barberId: 'z', firstName: 'Zoe', lastName: 'King' }),
        barber({
          barberId: 'm',
          firstName: 'Marcus',
          lastName: 'Bell',
          bio: 'Fades and sharp line-ups.',
          serviceIds: ['fade', 'unknown', 'beard', 'kids'],
        }),
      ]),
    );

    expect(texts('.name')).toEqual(['Marcus', 'Zoe']);
    expect(texts('.bio')).toEqual(['Fades and sharp line-ups.']);
    expect(texts('.tag')).toEqual(['Skin fade', 'Beard trim']);
  });

  it('shows the photo when there is one, and the initials otherwise', async () => {
    await open(
      of([
        barber({ barberId: 'a', firstName: 'Ana', lastName: 'Diaz', profilePhotoUrl: '/ana.jpg' }),
        barber({ barberId: 'j', firstName: 'Jay', lastName: 'Tremblay' }),
      ]),
    );

    const avatars = page.querySelectorAll('.avatar');
    expect(avatars[0].querySelector('img')?.getAttribute('src')).toBe('/ana.jpg');
    expect(avatars[1].textContent.trim()).toBe('JT');
  });

  it('still lists the barbers without tags when the services fail to load', async () => {
    await open(
      of([barber({ serviceIds: ['fade'] })]),
      throwError(() => new Error('down')),
    );

    expect(texts('.name')).toEqual(['Sam']);
    expect(page.querySelector('.tags')).toBeNull();
  });

  it('offers to retry when the barbers fail to load', async () => {
    await open(throwError(() => new Error('down')));
    expect(page.textContent).toContain('home.barbers.error');

    api.getActiveBarbers.mockReturnValue(of([barber({})]));
    page.querySelector<HTMLButtonElement>('.status button')!.click();
    await fixture.whenStable();

    expect(texts('.name')).toEqual(['Sam']);
  });

  it('says when there is no barber to show', async () => {
    await open(of([]));

    expect(page.textContent).toContain('home.barbers.empty');
    expect(page.querySelector('a[href="/barbers"]')).not.toBeNull();
  });
});
