import { registerLocaleData } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import localeEnCa from '@angular/common/locales/en-CA';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { Observable, of, throwError } from 'rxjs';
import { BarberService } from '../../../core/catalog/catalog.models';
import { CatalogService } from '../../../core/catalog/catalog.service';
import { ManageServicesPage } from './manage-services-page';

describe('ManageServicesPage', () => {
  let fixture: ComponentFixture<ManageServicesPage>;
  let page: HTMLElement;
  let catalog: {
    getAllServices: ReturnType<typeof vi.fn>;
    deactivateService: ReturnType<typeof vi.fn>;
  };

  const haircut: BarberService = {
    serviceId: 's-1',
    name: 'Haircut',
    description: 'Clipper or scissors, wash included',
    category: 'HAIRCUT',
    durationMinutes: 45,
    price: 35,
    active: true,
  };

  const colour: BarberService = {
    serviceId: 's-2',
    name: 'Colour treatment',
    description: 'Price set at consultation',
    category: 'COLOUR',
    durationMinutes: 90,
    price: 60,
    active: false,
  };

  beforeAll(() => registerLocaleData(localeEnCa));

  async function load(services: Observable<BarberService[]>) {
    localStorage.clear();
    catalog = { getAllServices: vi.fn(() => services), deactivateService: vi.fn() };

    await TestBed.configureTestingModule({
      imports: [ManageServicesPage],
      providers: [provideTranslateService(), { provide: CatalogService, useValue: catalog }],
    }).compileComponents();

    fixture = TestBed.createComponent(ManageServicesPage);
    page = fixture.nativeElement;
    await fixture.whenStable();
  }

  const rows = () => Array.from(page.querySelectorAll('tbody tr'));

  it('lists every service by name, hidden ones included, with category, price and status', async () => {
    await load(of([haircut, colour]));

    expect(rows().length).toBe(2);
    expect(rows()[0].textContent).toContain('Colour treatment');
    expect(rows()[0].textContent).toContain('admin.services.categories.colour');
    expect(rows()[0].textContent).toContain('admin.services.status.hidden');
    expect(rows()[1].textContent).toContain('Haircut');
    expect(rows()[1].textContent).toContain('$35.00');
    expect(rows()[1].textContent).toContain('admin.services.status.active');
  });

  it('filters the displayed services by search and status without changing the catalog', async () => {
    await load(of([haircut, colour]));
    const component = fixture.componentInstance;
    component.statusFilter.set('hidden');
    await fixture.whenStable();
    expect(rows().length).toBe(1);
    expect(rows()[0].textContent).toContain('Colour treatment');
    component.statusFilter.set('all');
    component.search.set('HAIRCUT');
    await fixture.whenStable();
    expect(rows().length).toBe(1);
    expect(rows()[0].textContent).toContain('Haircut');
    expect(component.services().length).toBe(2);
    expect(catalog.getAllServices).toHaveBeenCalledTimes(1);
  });

  it('offers Delete only for active services', async () => {
    await load(of([haircut, colour]));

    expect(rows()[0].querySelector('.delete')).toBeNull();
    expect(rows()[1].querySelector('.delete')).not.toBeNull();
  });

  it('shows a message when the services cannot be loaded', async () => {
    await load(throwError(() => new HttpErrorResponse({ status: 0 })));

    expect(page.querySelector('.form-error')!.textContent).toContain('auth.errors.unavailable');
  });

  it('opens the add popup, then shows the new service in the list', async () => {
    await load(of([haircut]));

    (page.querySelector('.add') as HTMLButtonElement).click();
    await fixture.whenStable();
    expect(page.querySelector('app-service-form-dialog')).not.toBeNull();

    fixture.componentInstance.onSaved({ ...haircut, serviceId: 's-3', name: 'Beard cut' });
    await fixture.whenStable();

    expect(page.querySelector('app-service-form-dialog')).toBeNull();
    expect(rows().map((row) => row.querySelector('.service-name')!.textContent)).toEqual([
      'Beard cut',
      'Haircut',
    ]);
  });

  it('opens the edit popup with the service of the row', async () => {
    await load(of([haircut]));

    (rows()[0].querySelector('.edit') as HTMLButtonElement).click();
    await fixture.whenStable();

    expect(page.textContent).toContain('admin.services.form.editTitle');
    expect((page.querySelector('#service-name') as HTMLInputElement).value).toBe('Haircut');
  });

  it('asks before deleting, then hides the service without removing it from the list', async () => {
    await load(of([haircut]));
    catalog.deactivateService.mockReturnValue(of(undefined));

    (rows()[0].querySelector('.delete') as HTMLButtonElement).click();
    await fixture.whenStable();
    expect(page.querySelector('[role="alertdialog"]')!.textContent).toContain(
      'admin.services.deactivate.title',
    );

    (page.querySelector('.confirm') as HTMLButtonElement).click();
    await fixture.whenStable();

    expect(catalog.deactivateService).toHaveBeenCalledWith('s-1');
    expect(page.querySelector('[role="alertdialog"]')).toBeNull();
    expect(rows().length).toBe(1);
    expect(rows()[0].textContent).toContain('admin.services.status.hidden');
  });

  it('does nothing when the delete is cancelled', async () => {
    await load(of([haircut]));

    (rows()[0].querySelector('.delete') as HTMLButtonElement).click();
    await fixture.whenStable();
    (page.querySelector('[role="alertdialog"] .btn-secondary') as HTMLButtonElement).click();
    await fixture.whenStable();

    expect(catalog.deactivateService).not.toHaveBeenCalled();
    expect(page.querySelector('[role="alertdialog"]')).toBeNull();
  });
});
