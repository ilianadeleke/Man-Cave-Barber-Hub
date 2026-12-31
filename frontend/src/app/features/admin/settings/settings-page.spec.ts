import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { SettingsPage } from './settings-page';

describe('SettingsPage', () => {
  it('has a Billing section that expands to Invoices, closed at first', async () => {
    await TestBed.configureTestingModule({
      imports: [SettingsPage],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideTranslateService()],
    }).compileComponents();

    const fixture = TestBed.createComponent(SettingsPage);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http
      .expectOne('/api/v1/invoices/settings')
      .flush(null, { status: 204, statusText: 'No Content' });
    http.expectOne('/api/v1/shop-hours').flush({ weeklyHours: [], closedDates: [] });
    http
      .expectOne('/api/v1/shop-hours/cancellation-policy')
      .flush({ noticeHours: 24, updatedAt: '' });
    http.verify();
    expect(
      fixture.nativeElement.querySelector('#settings-cancellations app-cancellation-policy-form'),
    ).not.toBeNull();
    http.verify();
    expect(
      fixture.nativeElement.querySelector('#settings-business-hours app-business-hours-form'),
    ).not.toBeNull();

    const billing: HTMLDetailsElement = fixture.nativeElement.querySelector('#settings-billing');
    const invoices: HTMLDetailsElement = billing.querySelector('#settings-billing-invoices')!;
    expect(billing.querySelector('summary')!.textContent).toContain('settings.billing.title');
    expect(invoices.querySelector('summary')!.textContent).toContain('settings.invoices.title');
    expect(billing.open).toBe(false);
    expect(invoices.open).toBe(false);
    expect(invoices.querySelector('app-billing-settings-form')).not.toBeNull();
  });
});
