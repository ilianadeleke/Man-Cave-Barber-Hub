import { registerLocaleData } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import localeEnCa from '@angular/common/locales/en-CA';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { Observable, Subject, of, throwError } from 'rxjs';
import {
  InvoiceSearch,
  InvoiceSummary,
  InvoicesService,
} from '../../../core/billing/invoices.service';
import { InvoicesPage } from './invoices-page';

registerLocaleData(localeEnCa);

describe('InvoicesPage', () => {
  let fixture: ComponentFixture<InvoicesPage>;
  let component: InvoicesPage;
  let page: HTMLElement;
  let api: { search: ReturnType<typeof vi.fn>; resend: ReturnType<typeof vi.fn> };

  const alex: InvoiceSummary = {
    invoiceId: 'i-1',
    invoiceNumber: 'INV-1049',
    customerName: 'Alex Martin',
    customerEmail: 'alex@example.com',
    appointmentDate: '2027-01-05',
    startTime: '10:30:00',
    serviceName: 'Haircut',
    barberName: 'Sam Fade',
    total: 40.24,
    emailStatus: 'FAILED',
  };
  const unknown: InvoiceSummary = {
    ...alex,
    invoiceId: 'i-2',
    invoiceNumber: 'INV-1050',
    customerName: null,
    customerEmail: null,
  };

  async function load(
    answer: Observable<InvoiceSearch> = of({ invoices: [alex, unknown], more: false }),
  ) {
    api = { search: vi.fn(() => answer), resend: vi.fn() };
    await TestBed.configureTestingModule({
      imports: [InvoicesPage],
      providers: [provideTranslateService(), { provide: InvoicesService, useValue: api }],
    }).compileComponents();
    fixture = TestBed.createComponent(InvoicesPage);
    component = fixture.componentInstance;
    page = fixture.nativeElement;
    await fixture.whenStable();
  }

  const rows = () => Array.from(page.querySelectorAll('tbody tr'));
  const click = async (selector: string) => {
    page.querySelector<HTMLButtonElement>(selector)!.click();
    await fixture.whenStable();
  };

  it('lists the latest invoices when it opens', async () => {
    await load();

    expect(api.search).toHaveBeenCalledWith('', '');
    expect(rows()[0].textContent).toContain('INV-1049');
    expect(rows()[0].textContent).toContain('alex@example.com');
    expect(rows()[0].textContent).toContain('40.24');
    expect(rows()[0].textContent).toContain('admin.invoices.status.FAILED');
    expect(rows()[1].textContent).toContain('admin.invoices.noEmail');
    expect(page.querySelector('.more')).toBeNull();
  });

  it('searches with the filters, then clears them', async () => {
    await load();
    component.filters.setValue({ text: ' alex ', date: '2027-01-05' });
    await click('button[type="submit"]');
    expect(api.search).toHaveBeenLastCalledWith('alex', '2027-01-05');

    await click('.filter-actions .btn-secondary');
    expect(api.search).toHaveBeenLastCalledWith('', '');
  });

  it('does not search with an invalid date', async () => {
    await load();
    component.filters.setValue({ text: '', date: '2027-02-30' });
    component.search();

    expect(api.search).toHaveBeenCalledTimes(1);
  });

  it('says when there are no invoices, no results or more results', async () => {
    await load(of({ invoices: [], more: false }));
    expect(page.textContent).toContain('admin.invoices.empty');

    component.filters.patchValue({ text: 'nobody' });
    component.search();
    await fixture.whenStable();
    expect(page.textContent).toContain('admin.invoices.noResults');

    api.search.mockReturnValue(of({ invoices: [alex], more: true }));
    component.search();
    await fixture.whenStable();
    expect(page.querySelector('.more')).not.toBeNull();
  });

  it('shows an error when the invoices cannot be loaded', async () => {
    await load(throwError(() => new HttpErrorResponse({ status: 500 })));

    expect(page.querySelector('[role="alert"]')).not.toBeNull();
  });

  it('resends in one click and confirms it', async () => {
    await load();
    api.resend.mockReturnValue(of({ ...alex, emailStatus: 'SENT' }));

    await click('.resend');

    expect(api.resend).toHaveBeenCalledWith('i-1', 'alex@example.com');
    expect(rows()[0].textContent).toContain('admin.invoices.status.SENT');
    expect(rows()[0].querySelector('.result')?.textContent).toContain('admin.invoices.sentTo');
    expect(page.querySelector('[role="status"]')?.textContent).toContain('admin.invoices.sentTo');
  });

  it('shows an error on the row when the resend fails', async () => {
    await load();
    api.resend.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 502 })));

    await click('.resend');

    expect(rows()[0].querySelector('.result-failed')?.textContent).toContain(
      'admin.invoices.errors.notSent',
    );
    expect(component.sendingId()).toBeNull();
  });

  it('ignores more clicks while an invoice is being sent', async () => {
    await load();
    api.resend.mockReturnValue(new Subject());

    await click('.resend');
    await click('.resend');

    expect(api.resend).toHaveBeenCalledTimes(1);
  });

  it('asks for an address when the customer has none', async () => {
    await load();

    component.resend(unknown);
    await fixture.whenStable();

    expect(api.resend).not.toHaveBeenCalled();
    expect(page.querySelector('[role="dialog"]')).not.toBeNull();
  });

  it('updates the row after sending to another address', async () => {
    await load();
    await click('.change-email');
    expect(component.toChange()).toEqual(alex);

    component.onSent({ ...alex, customerEmail: 'new@example.com', emailStatus: 'SENT' });
    await fixture.whenStable();

    expect(page.querySelector('[role="dialog"]')).toBeNull();
    expect(rows()[0].textContent).toContain('new@example.com');
  });
});
