import { registerLocaleData } from '@angular/common';
import localeEnCa from '@angular/common/locales/en-CA';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { provideTranslateService } from '@ngx-translate/core';
import { Observable, of, throwError } from 'rxjs';
import { UserRole } from '../../../core/auth/authorization.config';
import { mockAuthorizationUser } from '../../../core/auth/authorization-test-support';
import { BarberService } from '../../../core/catalog/catalog.models';
import { CatalogService } from '../../../core/catalog/catalog.service';
import { NotFoundPage } from './not-found-page';

function service(id: string, name: string): BarberService {
  return {
    serviceId: id,
    name,
    description: '',
    category: 'HAIRCUT',
    durationMinutes: 30,
    price: 35,
    active: true,
  };
}

describe('NotFoundPage', () => {
  let getActiveServices: ReturnType<typeof vi.fn>;

  beforeAll(() => registerLocaleData(localeEnCa));

  async function render(
    services: Observable<BarberService[]>,
    role: UserRole | null = null,
  ): Promise<HTMLElement> {
    localStorage.clear();
    getActiveServices = vi.fn(() => services);
    TestBed.configureTestingModule({
      imports: [NotFoundPage],
      providers: [
        provideRouter([]),
        provideTranslateService(),
        { provide: AuthService, useValue: mockAuthorizationUser(role) },
        { provide: CatalogService, useValue: { getActiveServices } },
      ],
    });
    const fixture = TestBed.createComponent(NotFoundPage);
    await fixture.whenStable();
    return fixture.nativeElement;
  }

  const links = (page: HTMLElement) =>
    Array.from(page.querySelectorAll('.actions a')).map((a) => [
      a.textContent.trim(),
      a.getAttribute('href'),
    ]);

  it('shows the 404 title and links back home and to booking', async () => {
    const page = await render(of([]));

    expect(page.querySelector('.code')?.textContent).toContain('404');
    expect(page.querySelector('h1')?.textContent).toContain('system.notFound.title');
    expect(links(page)).toEqual([
      ['system.backHome', '/'],
      ['header.bookNow', '/customer/book'],
    ]);
  });

  it('hides "Book now" for staff, who cannot book', async () => {
    const page = await render(of([]), 'BARBER');
    expect(links(page)).toEqual([['system.backHome', '/']]);
  });

  it('suggests the first three active services, with price and duration', async () => {
    const page = await render(
      of([
        service('1', 'Haircut'),
        service('2', 'Beard'),
        service('3', 'Shave'),
        service('4', 'Kids'),
      ]),
    );

    const cards = Array.from(page.querySelectorAll('.services li'));
    expect(cards.map((card) => card.querySelector('h3')?.textContent.trim())).toEqual([
      'Haircut',
      'Beard',
      'Shave',
    ]);
    expect(cards[0].textContent).toContain('$35.00');
    expect(getActiveServices).toHaveBeenCalledTimes(1);
  });

  it('hides the suggestions when the catalog cannot be loaded', async () => {
    const page = await render(throwError(() => new Error('down')));

    expect(page.querySelector('.suggestions')).toBeNull();
    expect(page.querySelector('h1')).not.toBeNull();
  });
});
