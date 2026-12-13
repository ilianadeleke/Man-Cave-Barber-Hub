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
    TestBed.inject(HttpTestingController).match('/api/v1/invoices/settings');

    const billing: HTMLDetailsElement = fixture.nativeElement.querySelector('#settings-billing');
    const invoices: HTMLDetailsElement = billing.querySelector('#settings-billing-invoices')!;
    expect(billing.querySelector('summary')!.textContent).toContain('settings.billing.title');
    expect(invoices.querySelector('summary')!.textContent).toContain('settings.invoices.title');
    expect(billing.open).toBe(false);
    expect(invoices.open).toBe(false);
    expect(invoices.querySelector('app-billing-settings-form')).not.toBeNull();
  });
});
