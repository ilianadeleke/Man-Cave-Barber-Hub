import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { provideTranslateService } from '@ngx-translate/core';
import { Observable, of, throwError } from 'rxjs';
import { UserRole } from '../../../core/auth/authorization.config';
import { mockAuthorizationUser } from '../../../core/auth/authorization-test-support';
import { ShopInfo, ShopInfoService } from '../../../core/billing/shop-info.service';
import { BarberService } from '../../../core/catalog/catalog.models';
import { CatalogService } from '../../../core/catalog/catalog.service';
import {
  ShopHoursService,
  ShopSchedule,
} from '../../admin/settings/business-hours/shop-hours.service';
import { EmployeeApiClient } from '../../employees/services/employee-api-client';
import { HomeMediaService } from '../home-media.service';
import { HomePage } from './home-page';

function service(name: string, overrides: Partial<BarberService> = {}): BarberService {
  return {
    serviceId: `s-${name}`,
    name,
    description: '',
    category: 'HAIRCUT',
    durationMinutes: 30,
    price: 35,
    active: true,
    badge: null,
    priceFrom: false,
    ...overrides,
  };
}

const SERVICES = [
  service('Haircut', { badge: 'Popular' }),
  service('Haircut and Beard', { price: 50, durationMinutes: 60 }),
  service('Beard cut', { category: 'BEARD', price: 30 }),
  service('Scissors cut', { price: 50, durationMinutes: 45 }),
  service('Kids cut', { category: 'KIDS', price: 22.5, badge: 'New' }),
];

const SHOP: ShopInfo = {
  businessName: 'Man Cave Barber Studio',
  phone: '+15146042040',
  street: '3678 Ch. de Chambly',
  city: 'Longueuil',
  province: 'QC',
  postalCode: 'J4L 1N8',
};

const weekday = (dayOfWeek: number) => ({
  dayOfWeek,
  openTime: '10:00:00',
  closeTime: '19:00:00',
  closed: false,
});

const SCHEDULE: ShopSchedule = {
  weeklyHours: [
    weekday(1),
    weekday(2),
    weekday(3),
    weekday(4),
    weekday(5),
    { dayOfWeek: 6, openTime: '10:00', closeTime: '18:00', closed: false },
    { dayOfWeek: 7, openTime: null, closeTime: null, closed: true },
  ],
  closedDates: [],
};

describe('HomePage', () => {
  let fixture: ComponentFixture<HomePage>;
  let page: HTMLElement;
  let catalog: { getActiveServices: ReturnType<typeof vi.fn> };
  let hours: { get: ReturnType<typeof vi.fn> };

  async function open(
    options: {
      services$?: Observable<BarberService[]>;
      schedule$?: Observable<ShopSchedule>;
      role?: UserRole | null;
      shop?: ShopInfo;
    } = {},
  ) {
    catalog = { getActiveServices: vi.fn().mockReturnValue(options.services$ ?? of(SERVICES)) };
    hours = { get: vi.fn().mockReturnValue(options.schedule$ ?? of(SCHEDULE)) };

    await TestBed.configureTestingModule({
      imports: [HomePage],
      providers: [
        provideRouter([]),
        provideTranslateService(),
        { provide: CatalogService, useValue: catalog },
        { provide: ShopHoursService, useValue: hours },
        {
          provide: EmployeeApiClient,
          useValue: {
            getActiveBarbers: () =>
              of([
                {
                  barberId: 'b1',
                  firstName: 'Sofia',
                  lastName: 'Reyes',
                  bio: null,
                  profilePhotoUrl: null,
                  serviceIds: [],
                },
              ]),
          },
        },
        { provide: AuthService, useValue: mockAuthorizationUser(options.role ?? null) },
      ],
    }).compileComponents();

    if (options.shop) TestBed.inject(ShopInfoService).set(options.shop);
    fixture = TestBed.createComponent(HomePage);
    page = fixture.nativeElement;
    await fixture.whenStable();
  }

  const texts = (selector: string) =>
    Array.from(page.querySelectorAll(selector)).map((el) => el.textContent.trim());
  const heroBook = () => page.querySelector<HTMLAnchorElement>('.hero a.btn-primary');

  it('shows every active service in the carousel, featured ones first', async () => {
    await open();

    expect(texts('app-home-services .name')).toEqual([
      'Haircut',
      'Kids cut',
      'Haircut and Beard',
      'Beard cut',
      'Scissors cut',
    ]);
    expect(texts('.badge')).toEqual(['Popular', 'New']);
    expect(page.querySelector('a[href="/services"]')?.textContent).toContain(
      'home.services.seeAll',
    );
  });

  it('offers to retry when the services fail to load', async () => {
    await open({ services$: throwError(() => new Error('down')) });
    expect(page.querySelector('app-home-services .notice')?.textContent).toContain(
      'home.services.error',
    );

    catalog.getActiveServices.mockReturnValue(of(SERVICES));
    page.querySelector<HTMLButtonElement>('app-home-services .notice button')!.click();
    await fixture.whenStable();

    expect(texts('app-home-services .name')).toHaveLength(5);
  });

  it('shows the arrows only when there are more cards than fit, and scrolls one page', async () => {
    await open();
    expect(page.querySelector('.arrow')).toBeNull();

    const track = page.querySelector<HTMLElement>('.track')!;
    Object.defineProperty(track, 'clientWidth', { configurable: true, value: 800 });
    Object.defineProperty(track, 'scrollWidth', { configurable: true, value: 1700 });
    track.scrollBy = vi.fn();
    track.dispatchEvent(new Event('scroll'));
    await fixture.whenStable();

    const [previous, next] = Array.from(page.querySelectorAll<HTMLButtonElement>('.arrow'));
    expect(previous.disabled).toBe(true);
    expect(next.disabled).toBe(false);

    next.click();
    expect(track.scrollBy).toHaveBeenCalledWith({ left: 800, behavior: 'smooth' });

    track.scrollLeft = 900;
    track.dispatchEvent(new Event('scroll'));
    await fixture.whenStable();
    expect(previous.disabled).toBe(false);
    expect(next.disabled).toBe(true);
  });

  it('sends visitors to the login page from Book now', async () => {
    await open();

    expect(heroBook()?.getAttribute('href')).toBe('/login');
    expect(page.querySelector('app-home-services .book')?.getAttribute('href')).toBe('/login');
  });

  it('sends customers to the booking page, with the service picked on a card', async () => {
    await open({ role: 'CUSTOMER' });

    expect(heroBook()?.getAttribute('href')).toBe('/customer/book');
    expect(page.querySelector('app-home-services .book')?.getAttribute('href')).toBe(
      '/customer/book?serviceId=s-Haircut',
    );
  });

  it('lets customers book with a barber picked on a card', async () => {
    await open({ role: 'CUSTOMER' });

    expect(page.querySelector('app-home-barbers .book')?.getAttribute('href')).toBe(
      '/customer/book?barberId=b1',
    );
  });

  it('sends visitors to the login page from a barber card', async () => {
    await open();

    expect(page.querySelector('app-home-barbers .book')?.getAttribute('href')).toBe('/login');
  });

  it('hides Book now for barbers and admins', async () => {
    await open({ role: 'ADMIN' });

    expect(heroBook()).toBeNull();
    expect(page.querySelector('app-home-services .book')).toBeNull();
    expect(page.querySelector('app-home-barbers .book')).toBeNull();
  });

  it('groups the opening hours from the shop schedule', async () => {
    await open();

    const rows = Array.from(page.querySelectorAll('.hours tr')).map((row) =>
      Array.from(row.children).map((cell) => cell.textContent.trim()),
    );
    expect(rows).toEqual([
      ['home.visit.dayRange', '10:00 – 19:00'],
      ['home.visit.days.6', '10:00 – 18:00'],
      ['home.visit.days.7', 'home.visit.closed'],
    ]);
  });

  it('still shows the address and phone when the hours fail to load', async () => {
    await open({ schedule$: throwError(() => new Error('down')), shop: SHOP });

    expect(page.querySelector('.hours')).toBeNull();
    expect(page.querySelector('app-home-visit')?.textContent).toContain(
      'home.visit.hoursUnavailable',
    );
    expect(page.querySelector('address')?.textContent).toContain('3678 Ch. de Chambly');
    expect(page.querySelector('.phone')?.getAttribute('href')).toBe('tel:+15146042040');
  });

  it('hides the address, phone and map link until the shop information is there', async () => {
    await open();

    expect(page.querySelector('address')).toBeNull();
    expect(page.querySelector('.phone')).toBeNull();
    expect(page.querySelector('.map a')).toBeNull();
    expect(page.textContent).toContain('home.visit.addressLoading');
  });

  it('says when there is no service to show yet', async () => {
    await open({ services$: of([]) });

    expect(page.querySelector('app-home-services app-empty-state')?.textContent).toContain(
      'home.services.empty',
    );
  });

  it('shows the active barbers, and the reviews as coming soon', async () => {
    await open();

    expect(texts('app-home-barbers .name')).toEqual(['Sofia']);
    expect(page.querySelector('app-home-barbers a[href="/barbers"]')).not.toBeNull();
    expect(texts('.author')).toHaveLength(3);
    expect(texts('.soon')).toEqual(['home.comingSoon']);
  });

  it('uses solid colours until a picture is set', async () => {
    await open();
    const hero = page.querySelector<HTMLElement>('.hero')!;
    expect(hero.style.backgroundImage).toBe('');
    expect(page.querySelector('.media app-service-icon')).not.toBeNull();

    TestBed.inject(HomeMediaService).set({
      hero: '/images/hero.jpg',
      services: { 's-Haircut': '/images/haircut.jpg' },
    });
    await fixture.whenStable();

    expect(hero.classList).toContain('has-image');
    expect(hero.style.backgroundImage).toContain('/images/hero.jpg');
    const firstMedia = page.querySelector<HTMLElement>('.media')!;
    expect(firstMedia.style.backgroundImage).toContain('/images/haircut.jpg');
    expect(firstMedia.querySelector('app-service-icon')).toBeNull();
  });
});
