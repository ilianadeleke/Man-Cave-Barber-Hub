import { Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { finalize } from 'rxjs';
import { generalErrorKey, readApiError } from '../../../core/auth/form-errors';
import {
  InvoiceSummary,
  InvoicesService,
  resendErrorKey,
} from '../../../core/billing/invoices.service';
import { AppValidators } from '../../../core/validation/app-validators';
import { Card } from '../../../shared/components/card/card';
import { EmptyState } from '../../../shared/components/empty-state/empty-state';
import { FormInput } from '../../../shared/components/form-input/form-input';
import { LoadingState } from '../../../shared/components/loading-state/loading-state';
import { SectionHeading } from '../../../shared/components/section-heading/section-heading';
import { LocalCurrencyPipe } from '../../../shared/pipes/local-currency.pipe';
import { LocalDatePipe } from '../../../shared/pipes/local-date.pipe';
import { ResendInvoiceDialog } from '../resend-invoice-dialog/resend-invoice-dialog';

interface ResendResult {
  invoiceId: string;
  sent: boolean;
  key: string;
  params: { number: string; email: string | null };
}

@Component({
  imports: [
    ReactiveFormsModule,
    TranslatePipe,
    Card,
    EmptyState,
    FormInput,
    LoadingState,
    LocalCurrencyPipe,
    LocalDatePipe,
    ResendInvoiceDialog,
    SectionHeading,
  ],
  selector: 'app-invoices-page',
  styleUrls: ['../admin.css', '../admin-table.css', './invoices-page.css'],
  templateUrl: './invoices-page.html',
})
export class InvoicesPage {
  private readonly invoicesApi = inject(InvoicesService);
  private readonly fb = inject(NonNullableFormBuilder);

  readonly filters = this.fb.group({ text: '', date: ['', AppValidators.date()] });
  readonly filtered = signal(false);
  readonly invoices = signal<InvoiceSummary[]>([]);
  readonly more = signal(false);
  readonly loading = signal(false);
  readonly loadError = signal<string | null>(null);

  readonly sendingId = signal<string | null>(null);
  readonly result = signal<ResendResult | null>(null);
  readonly toChange = signal<InvoiceSummary | null>(null);

  constructor() {
    this.search();
  }

  search(): void {
    if (this.loading()) return;
    if (this.filters.invalid) {
      this.filters.markAllAsTouched();
      return;
    }
    const text = this.filters.getRawValue().text.trim();
    const date = this.filters.getRawValue().date;
    this.result.set(null);
    this.loadError.set(null);
    this.loading.set(true);
    this.invoicesApi
      .search(text, date)
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: ({ invoices, more }) => {
          this.invoices.set(invoices);
          this.more.set(more);
          this.filtered.set(!!text || !!date);
        },
        error: (error: unknown) => this.loadError.set(generalErrorKey(readApiError(error))),
      });
  }

  clear(): void {
    this.filters.reset();
    this.search();
  }

  resend(invoice: InvoiceSummary): void {
    if (this.sendingId()) return;
    if (!invoice.customerEmail) {
      this.changeEmail(invoice);
      return;
    }
    this.result.set(null);
    this.sendingId.set(invoice.invoiceId);
    this.invoicesApi
      .resend(invoice.invoiceId, invoice.customerEmail)
      .pipe(finalize(() => this.sendingId.set(null)))
      .subscribe({
        next: (sent) => this.onSent(sent),
        error: (error: unknown) =>
          this.showResult(invoice, false, resendErrorKey(readApiError(error).status)),
      });
  }

  changeEmail(invoice: InvoiceSummary): void {
    this.result.set(null);
    this.toChange.set(invoice);
  }

  closeDialog(): void {
    this.toChange.set(null);
  }

  onSent(sent: InvoiceSummary): void {
    this.invoices.update((invoices) =>
      invoices.map((invoice) => (invoice.invoiceId === sent.invoiceId ? sent : invoice)),
    );
    this.showResult(sent, true, 'admin.invoices.sentTo');
    this.closeDialog();
  }

  private showResult(invoice: InvoiceSummary, sent: boolean, key: string): void {
    this.result.set({
      invoiceId: invoice.invoiceId,
      sent,
      key,
      params: { number: invoice.invoiceNumber, email: invoice.customerEmail },
    });
  }
}
