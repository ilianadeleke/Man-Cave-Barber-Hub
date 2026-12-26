import { registerLocaleData } from '@angular/common';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import localeEnCa from '@angular/common/locales/en-CA';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { ShopInfoService } from '../../../../core/billing/shop-info.service';
import { BillingSettingsForm } from './billing-settings-form';
import { ShopBillingSettings } from './billing-settings.models';

// No translations are loaded, so the page shows translation keys: the tests check those.
const URL = '/api/v1/invoices/settings';

const saved: ShopBillingSettings = {
  businessName: 'Man Cave Barber Shop',
  email: 'owner@mancave.ca',
  phone: '+15145550123',
  street: '123 Rue Saint-Denis',
  city: 'Montréal',
  province: 'QC',
  postalCode: 'H2X 1Y4',
  gstNumber: '123456789RT0001',
  qstNumber: '1234567890TQ0001',
  gstRate: 5,
  qstRate: 9.975,
  invoicePrefix: 'INV',
  invoiceNote: null,
  updatedAt: '2026-12-09T21:00:00Z',
};

describe('BillingSettingsForm', () => {
  let fixture: ComponentFixture<BillingSettingsForm>;
  let http: HttpTestingController;

  const text = () => fixture.nativeElement.textContent as string;
  const submit = async () => {
    fixture.nativeElement.querySelector('button[type="submit"]').click();
    await fixture.whenStable();
  };

  beforeAll(() => registerLocaleData(localeEnCa));

  beforeEach(async () => {
    localStorage.clear();
    await TestBed.configureTestingModule({
      imports: [BillingSettingsForm],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideTranslateService()],
    }).compileComponents();

    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(BillingSettingsForm);
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  it('shows the saved information and an invoice preview with the taxes', async () => {
    http.expectOne(URL).flush(saved);
    await fixture.whenStable();

    expect(fixture.componentInstance.form.controls.gstNumber.value).toBe('123456789RT0001');
    const preview = fixture.nativeElement.querySelector('app-invoice-preview').textContent;
    expect(text()).not.toContain('billing.incomplete');
    expect(preview).toContain('Man Cave Barber Shop');
    expect(preview).toContain('1.75'); // GST 5% of $35
    expect(preview).toContain('3.49'); // QST 9.975% of $35
    expect(preview).toContain('40.24'); // total
    expect(preview).toContain('514-555-0123'); // +15145550123, shown the North American way
  });

  it('starts with the Quebec tax rates when nothing is saved yet', async () => {
    http.expectOne(URL).flush(null, { status: 204, statusText: 'No Content' });
    await fixture.whenStable();

    const { gstRate, qstRate, province } = fixture.componentInstance.form.controls;
    expect([gstRate.value, qstRate.value, province.value]).toEqual([5, 9.975, 'QC']);
    expect(text()).toContain('billing.firstTime');
    expect(fixture.nativeElement.querySelector('app-invoice-preview')).toBeNull();
  });

  it('shows the seeded information in the form and on the invoice, without the tax numbers', async () => {
    http.expectOne(URL).flush({ ...saved, email: null, gstNumber: null, qstNumber: null });
    await fixture.whenStable();

    const { street, gstNumber } = fixture.componentInstance.form.controls;
    expect(street.value).toBe('123 Rue Saint-Denis');
    expect(gstNumber.value).toBe('');
    const preview = fixture.nativeElement.querySelector('app-invoice-preview').textContent;
    expect(preview).toContain('123 Rue Saint-Denis');
    expect(preview).toContain('514-555-0123');
    expect(preview).not.toContain('null');
    expect(text()).toContain('billing.incomplete');
  });

  it('refuses an invalid GST number and a tax rate above 100 without calling the API', async () => {
    http.expectOne(URL).flush(saved);
    await fixture.whenStable();

    const form = fixture.componentInstance.form;
    form.controls.gstNumber.setValue('12345RT0001');
    form.controls.qstRate.setValue(105);
    await submit();

    http.expectNone({ method: 'PUT', url: URL });
    expect(text()).toContain('billing.errors.gstNumber');
    expect(text()).toContain('billing.errors.rate');
    expect(text()).toContain('billing.errors.invalid');
  });

  it('refuses a tax rate with more than 3 decimals', async () => {
    http.expectOne(URL).flush(saved);
    await fixture.whenStable();

    fixture.componentInstance.form.controls.qstRate.setValue(9.9751);
    await submit();

    http.expectNone({ method: 'PUT', url: URL });
    expect(text()).toContain('billing.errors.rate');
  });

  it('refuses a phone number with no digits', async () => {
    http.expectOne(URL).flush(saved);
    await fixture.whenStable();

    fixture.componentInstance.form.controls.phone.setValue('----------');
    await submit();

    http.expectNone({ method: 'PUT', url: URL });
    expect(text()).toContain('billing.errors.phone');
  });

  it('saves the billing information', async () => {
    http.expectOne(URL).flush(null, { status: 204, statusText: 'No Content' });
    await fixture.whenStable();

    const { updatedAt, ...values } = saved;
    fixture.componentInstance.form.setValue({ ...values, invoiceNote: '  ' });
    await submit();

    const request = http.expectOne({ method: 'PUT', url: URL });
    expect(request.request.body).toEqual({ ...values, invoiceNote: null });
    request.flush(saved);
    await fixture.whenStable();

    expect(text()).toContain('billing.saved');
    expect(TestBed.inject(ShopInfoService).info()?.street).toBe('123 Rue Saint-Denis');
    expect(fixture.nativeElement.querySelector('app-invoice-preview')).not.toBeNull();
    expect(fixture.componentInstance.form.dirty).toBe(false);
  });

  it('puts the backend field errors on the fields', async () => {
    http.expectOne(URL).flush(saved);
    await fixture.whenStable();

    fixture.componentInstance.form.markAsDirty();
    await submit();
    http
      .expectOne({ method: 'PUT', url: URL })
      .flush(
        { status: 422, fieldErrors: { qstNumber: 'Enter a QST number like 1234567890TQ0001.' } },
        { status: 422, statusText: 'Unprocessable Entity' },
      );
    await fixture.whenStable();

    expect(text()).toContain('Enter a QST number like 1234567890TQ0001.');
    expect(text()).toContain('billing.errors.invalid');
  });

  it('says when saving failed for another reason', async () => {
    http.expectOne(URL).flush(saved);
    await fixture.whenStable();

    await submit();
    http
      .expectOne({ method: 'PUT', url: URL })
      .flush(null, { status: 500, statusText: 'Server Error' });
    await fixture.whenStable();

    expect(text()).toContain('billing.errors.save');
  });
});
