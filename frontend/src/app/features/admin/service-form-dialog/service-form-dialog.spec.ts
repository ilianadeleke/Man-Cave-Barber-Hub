import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { of, throwError } from 'rxjs';
import { BarberService } from '../../../core/catalog/catalog.models';
import { CatalogService } from '../../../core/catalog/catalog.service';
import { ServiceFormDialog } from './service-form-dialog';

describe('ServiceFormDialog', () => {
  let fixture: ComponentFixture<ServiceFormDialog>;
  let page: HTMLElement;
  let catalog: { addService: ReturnType<typeof vi.fn>; updateService: ReturnType<typeof vi.fn> };

  const haircutAndBeard: BarberService = {
    serviceId: 's-2',
    name: 'Haircut and Beard',
    description: 'Full cut plus beard shape-up',
    category: 'PACKAGE',
    durationMinutes: 60,
    price: 50,
    active: true,
  };

  const validForm = {
    name: 'Skin fade',
    description: 'Short on the sides, blended up',
    category: 'HAIRCUT' as const,
    price: 40,
    durationMinutes: 45,
    active: true,
  };

  async function open(service: BarberService | null) {
    catalog = { addService: vi.fn(), updateService: vi.fn() };

    await TestBed.configureTestingModule({
      imports: [ServiceFormDialog],
      providers: [provideTranslateService(), { provide: CatalogService, useValue: catalog }],
    }).compileComponents();

    fixture = TestBed.createComponent(ServiceFormDialog);
    fixture.componentRef.setInput('service', service);
    page = fixture.nativeElement;
    await fixture.whenStable();
  }

  async function submit(values: Partial<typeof validForm> = validForm) {
    fixture.componentInstance.form.patchValue(values);
    page.querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
  }

  it('shows the fields of the design, with a category and a status', async () => {
    await open(null);

    for (const id of ['name', 'description', 'category', 'price', 'duration', 'status']) {
      expect(page.querySelector(`#service-${id}`)).not.toBeNull();
    }
    expect(page.querySelectorAll('#service-category option').length).toBe(8);
    expect(page.textContent).toContain('admin.services.form.addTitle');
  });

  it('shows what is missing and does not call the API when the form is empty', async () => {
    await open(null);

    await submit({});

    expect(catalog.addService).not.toHaveBeenCalled();
    expect(page.querySelectorAll('.field-error').length).toBe(5);
    expect(page.textContent).toContain('validation.required');
  });

  it('refuses a price of 0 and a duration that is not whole', async () => {
    await open(null);

    await submit({ ...validForm, price: 0, durationMinutes: 30.5 });

    expect(catalog.addService).not.toHaveBeenCalled();
    expect(page.querySelector('#service-price-error')!.textContent).toContain(
      'validation.positive',
    );
    expect(page.querySelector('#service-duration-error')!.textContent).toContain(
      'validation.wholeNumber',
    );
  });

  it('adds a service and gives it back to the page', async () => {
    await open(null);
    const created = { ...validForm, serviceId: 's-9' };
    catalog.addService.mockReturnValue(of(created));
    const saved = vi.fn();
    fixture.componentInstance.saved.subscribe(saved);

    await submit();

    expect(catalog.addService).toHaveBeenCalledWith({
      ...validForm,
      badge: null,
      priceFrom: false,
    });
    expect(saved).toHaveBeenCalledWith(created);
  });

  it('opens with the values of the service to edit and saves the changes', async () => {
    await open(haircutAndBeard);
    expect(page.textContent).toContain('admin.services.form.editTitle');
    expect(fixture.componentInstance.form.getRawValue()).toEqual({
      name: 'Haircut and Beard',
      description: 'Full cut plus beard shape-up',
      category: 'PACKAGE',
      price: 50,
      durationMinutes: 60,
      active: true,
      badge: '',
      priceFrom: false,
    });
    catalog.updateService.mockReturnValue(of({ ...haircutAndBeard, price: 55, active: false }));

    await submit({ price: 55, active: false });

    expect(catalog.updateService).toHaveBeenCalledWith('s-2', {
      name: 'Haircut and Beard',
      description: 'Full cut plus beard shape-up',
      category: 'PACKAGE',
      price: 55,
      durationMinutes: 60,
      active: false,
      badge: null,
      priceFrom: false,
    });
  });

  it('sends the trimmed badge and the starting price', async () => {
    await open(null);
    catalog.addService.mockReturnValue(of({ ...validForm, serviceId: 's-9' }));

    fixture.componentInstance.form.patchValue({ badge: '  Popular ', priceFrom: true });
    await submit();

    expect(catalog.addService).toHaveBeenCalledWith({
      ...validForm,
      badge: 'Popular',
      priceFrom: true,
    });
  });

  it('refuses a badge longer than 20 characters', async () => {
    await open(null);

    await submit({ ...validForm, badge: 'x'.repeat(21) } as Partial<typeof validForm>);

    expect(catalog.addService).not.toHaveBeenCalled();
    expect(page.querySelector('#service-badge-error')).not.toBeNull();
  });

  it('shows the backend message under the field it is about', async () => {
    await open(null);
    catalog.addService.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({
            status: 422,
            error: { fieldErrors: { price: 'Le prix doit être supérieur à 0 $.' } },
          }),
      ),
    );

    await submit();

    expect(page.querySelector('#service-price-error')!.textContent).toContain(
      'Le prix doit être supérieur à 0 $.',
    );
  });

  it('shows a general message when the servers cannot be reached', async () => {
    await open(null);
    catalog.addService.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 503 })));

    await submit();

    expect(page.querySelector('.form-error')!.textContent).toContain('auth.errors.unavailable');
  });

  it('closes on Cancel', async () => {
    await open(null);
    const cancelled = vi.fn();
    fixture.componentInstance.cancelled.subscribe(cancelled);

    (page.querySelector('button[type="button"]') as HTMLButtonElement).click();

    expect(cancelled).toHaveBeenCalled();
  });
});
