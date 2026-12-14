import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { provideTranslateService } from '@ngx-translate/core';
import { Observable, of, throwError } from 'rxjs';
import { UserRole } from '../../../core/auth/authorization.config';
import { mockAuthorizationUser } from '../../../core/auth/authorization-test-support';
import { TaxRates, TaxRatesService } from '../../../core/billing/tax-rates.service';
import { BarberService } from '../../../core/catalog/catalog.models';
import { CatalogService } from '../../../core/catalog/catalog.service';
import { ServicesPage } from './services-page';

function service(overrides: Partial<BarberService>): BarberService {
  return {
    serviceId: `s-${overrides.name ?? 'x'}`,
    name: 'Haircut',
    description: 'Clipper or scissors, wash included',
    category: 'HAIRCUT',
    durationMinutes: 45,
    price: 35,
    active: true,
    badge: null,
    priceFrom: false,
    ...overrides,
  };
}

// In the order the API returns them: by category, then name.
const SERVICES: BarberService[] = [
  service({ name: 'Haircut', badge: 'Popular' }),
  service({ name: 'Senior cut', description: '65 and over', price: 25, durationMinutes: 30 }),
  service({
    name: 'Beard cut',
    category: 'BEARD',
    description: 'Trim, line-up and hot towel',
    price: 30,
  }),
  service({ name: 'Colour treatment', category: 'COLOUR', price: 60, priceFrom: true }),
  service({ name: 'Kids cut', category: 'KIDS', description: '12 and under', price: 22.5 }),
  service({ name: 'Curls', category: 'PACKAGE', description: 'Curl définition', price: 120 }),
];

describe('ServicesPage', () => {
  let fixture: ComponentFixture<ServicesPage>;
  let page: HTMLElement;
  let catalog: { getActiveServices: ReturnType<typeof vi.fn> };
  let taxRates: { getTaxRates: ReturnType<typeof vi.fn> };

  async function open(
    services$: Observable<BarberService[]> = of(SERVICES),
    rates$: Observable<TaxRates | null> = of({ gstRate: 5, qstRate: 9.975 }),
    role: UserRole | null = null,
  ) {
    // jsdom has no scrolling; the page only calls these to bring a tab into view.
    Element.prototype.scrollIntoView = vi.fn();
    Element.prototype.scrollBy = vi.fn();
    catalog = { getActiveServices: vi.fn().mockReturnValue(services$) };
    taxRates = { getTaxRates: vi.fn().mockReturnValue(rates$) };

    await TestBed.configureTestingModule({
      imports: [ServicesPage],
      providers: [
        provideRouter([]),
        provideTranslateService(),
        { provide: CatalogService, useValue: catalog },
        { provide: TaxRatesService, useValue: taxRates },
        { provide: AuthService, useValue: mockAuthorizationUser(role) },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(ServicesPage);
    page = fixture.nativeElement;
    await fixture.whenStable();
  }

  const cardNames = () =>
    Array.from(page.querySelectorAll('.card-title')).map((el) => el.textContent.trim());
  const tab = (id: string) => page.querySelector<HTMLButtonElement>(`#tab-${id}`)!;

  async function clickTab(id: string) {
    tab(id).click();
    await fixture.whenStable();
  }

  async function search(text: string) {
    const input = page.querySelector<HTMLInputElement>('#service-search')!;
    input.value = text;
    input.dispatchEvent(new Event('input'));
    await fixture.whenStable();
  }

  it('counts the services in each tab and says "coming soon" for empty ones', async () => {
    await open();

    expect(tab('ALL').textContent).toContain('6');
    expect(tab('HAIRCUT').textContent).toContain('2');
    expect(tab('SHAVE').textContent).toContain('services.tabs.soon');
    expect(tab('SHAVE').querySelector('.tab-count')).toBeNull();
  });

  it('filters by tab and marks the selected tab', async () => {
    await open();

    await clickTab('HAIRCUT');

    expect(cardNames()).toEqual(['Haircut', 'Senior cut']);
    expect(tab('HAIRCUT').getAttribute('aria-selected')).toBe('true');
    expect(tab('ALL').getAttribute('aria-selected')).toBe('false');
  });

  it('searches names and descriptions, ignoring case and accents', async () => {
    await open();

    await search('DEFINITION');
    expect(cardNames()).toEqual(['Curls']);

    await search('hot towel');
    expect(cardNames()).toEqual(['Beard cut']);
  });

  it('moves between tabs with the arrow keys', async () => {
    await open();

    tab('ALL').dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowRight', bubbles: true }));
    await fixture.whenStable();
    expect(tab('HAIRCUT').getAttribute('aria-selected')).toBe('true');

    tab('HAIRCUT').dispatchEvent(new KeyboardEvent('keydown', { key: 'End', bubbles: true }));
    await fixture.whenStable();
    expect(tab('OTHER').getAttribute('aria-selected')).toBe('true');

    tab('OTHER').dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowRight', bubbles: true }));
    await fixture.whenStable();
    expect(tab('ALL').getAttribute('aria-selected')).toBe('true');
  });

  it('shows an error with a retry button when the services cannot be loaded', async () => {
    await open(throwError(() => new HttpErrorResponse({ status: 503 })));

    expect(page.querySelector('[role="alert"]')).not.toBeNull();
    catalog.getActiveServices.mockReturnValue(of(SERVICES));
    page.querySelector<HTMLButtonElement>('.retry button')!.click();
    await fixture.whenStable();

    expect(cardNames().length).toBe(6);
  });

  it('shows Book to visitors and customers but not to signed-in staff', async () => {
    await open(of(SERVICES), of(null), 'ADMIN');

    expect(page.querySelector('.book')).toBeNull();
    expect(cardNames().length).toBe(6);
  });
});
