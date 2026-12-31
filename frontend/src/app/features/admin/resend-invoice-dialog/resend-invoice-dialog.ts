import {
  Component,
  ElementRef,
  OnInit,
  afterNextRender,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { finalize } from 'rxjs';
import { applyApiFieldErrors, readApiError } from '../../../core/auth/form-errors';
import {
  INVOICE_EMAIL_MAX_LENGTH,
  InvoiceSummary,
  InvoicesService,
  resendErrorKey,
} from '../../../core/billing/invoices.service';
import { AppValidators } from '../../../core/validation/app-validators';
import { FormInput } from '../../../shared/components/form-input/form-input';
import { DialogFocus } from '../../../shared/directives/dialog-focus';

@Component({
  imports: [ReactiveFormsModule, TranslatePipe, FormInput, DialogFocus],
  selector: 'app-resend-invoice-dialog',
  styleUrls: ['../admin.css', '../service-form-dialog/service-form-dialog.css'],
  templateUrl: './resend-invoice-dialog.html',
})
export class ResendInvoiceDialog implements OnInit {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly invoicesApi = inject(InvoicesService);

  readonly invoice = input.required<InvoiceSummary>();
  readonly sent = output<InvoiceSummary>();
  readonly cancelled = output<void>();

  readonly form = this.fb.group({
    email: [
      '',
      [AppValidators.notBlank, AppValidators.email, Validators.maxLength(INVOICE_EMAIL_MAX_LENGTH)],
    ],
  });
  readonly sending = signal(false);
  readonly formError = signal<string | null>(null);

  private readonly emailInput = viewChild('emailInput', { read: ElementRef<HTMLElement> });

  constructor() {
    afterNextRender(() => this.emailInput()?.nativeElement.querySelector('input')?.focus());
  }

  ngOnInit(): void {
    this.form.setValue({ email: this.invoice().customerEmail ?? '' });
  }

  submit(): void {
    if (this.sending()) return;
    this.formError.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.sending.set(true);
    this.invoicesApi
      .resend(this.invoice().invoiceId, this.form.getRawValue().email.trim())
      .pipe(finalize(() => this.sending.set(false)))
      .subscribe({
        next: (invoice) => this.sent.emit(invoice),
        error: (error: unknown) => {
          const apiError = readApiError(error);
          if (!applyApiFieldErrors(this.form, apiError, {})) {
            this.formError.set(resendErrorKey(apiError.status));
          }
        },
      });
  }
}
