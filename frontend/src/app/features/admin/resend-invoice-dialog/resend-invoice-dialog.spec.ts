import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { Subject, of, throwError } from 'rxjs';
import { InvoiceSummary, InvoicesService } from '../../../core/billing/invoices.service';
import { ResendInvoiceDialog } from './resend-invoice-dialog';

describe('ResendInvoiceDialog', () => {
  let fixture: ComponentFixture<ResendInvoiceDialog>;
  let component: ResendInvoiceDialog;
  const resend = vi.fn();
  const invoice: InvoiceSummary = {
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

  async function open(customerEmail: string | null = invoice.customerEmail) {
    resend.mockReset();
    await TestBed.configureTestingModule({
      imports: [ResendInvoiceDialog],
      providers: [provideTranslateService(), { provide: InvoicesService, useValue: { resend } }],
    }).compileComponents();
    fixture = TestBed.createComponent(ResendInvoiceDialog);
    fixture.componentRef.setInput('invoice', { ...invoice, customerEmail });
    component = fixture.componentInstance;
    await fixture.whenStable();
  }

  it('starts with the current address and sends to the one typed', async () => {
    await open();
    const sent = vi.fn();
    component.sent.subscribe(sent);
    const updated = { ...invoice, customerEmail: 'new@example.com', emailStatus: 'SENT' };
    resend.mockReturnValue(of(updated));

    expect(component.form.getRawValue()).toEqual({ email: 'alex@example.com' });
    component.form.setValue({ email: ' new@example.com ' });
    component.submit();

    expect(resend).toHaveBeenCalledWith('i-1', 'new@example.com');
    expect(sent).toHaveBeenCalledWith(updated);
  });

  it('does not send to a missing or invalid address', async () => {
    await open(null);
    component.submit();
    component.form.setValue({ email: 'alex@example' });
    component.submit();

    expect(resend).not.toHaveBeenCalled();
    expect(component.form.controls.email.hasError('email')).toBe(true);
  });

  it('keeps the typed address and shows an error when the email fails', async () => {
    await open();
    resend.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 502 })));

    component.form.setValue({ email: 'new@example.com' });
    component.submit();
    await fixture.whenStable();

    expect(component.form.getRawValue()).toEqual({ email: 'new@example.com' });
    expect(fixture.nativeElement.querySelector('[role="alert"]').textContent).toContain(
      'admin.invoices.errors.notSent',
    );
    expect(component.sending()).toBe(false);
  });

  it('shows the field error of the API under the email', async () => {
    await open();
    resend.mockReturnValue(
      throwError(
        () =>
          new HttpErrorResponse({ status: 422, error: { fieldErrors: { email: 'Not valid' } } }),
      ),
    );

    component.submit();

    expect(component.form.controls.email.errors).toEqual({ server: 'Not valid' });
    expect(component.formError()).toBeNull();
  });

  it('sends only once while a request is running', async () => {
    await open();
    resend.mockReturnValue(new Subject());

    component.submit();
    component.submit();

    expect(resend).toHaveBeenCalledTimes(1);
  });
});
