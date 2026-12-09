import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { finalize } from 'rxjs';
import { readApiError } from '../../../../core/auth/form-errors';
import {
  BILLING_PHONE_PATTERN,
  DEFAULT_BILLING_VALUES,
  GST_NUMBER_PATTERN,
  INVOICE_PREFIX_PATTERN,
  POSTAL_CODE_PATTERN,
  PROVINCES,
  QST_NUMBER_PATTERN,
  ShopBillingSettings,
  ShopBillingSettingsRequest,
  maxDecimals,
} from './billing-settings.models';
import { BillingSettingsService } from './billing-settings.service';
import { InvoicePreview } from './invoice-preview';

type FieldName = keyof ShopBillingSettingsRequest;

/** Message shown when a field breaks its format rule (frontend check or the backend's 422). */
const FORMAT_ERRORS: Partial<Record<FieldName, string>> = {
  phone: 'billing.errors.phone',
  province: 'billing.errors.province',
  postalCode: 'billing.errors.postalCode',
  gstNumber: 'billing.errors.gstNumber',
  qstNumber: 'billing.errors.qstNumber',
  gstRate: 'billing.errors.rate',
  qstRate: 'billing.errors.rate',
  barberPercentage: 'billing.errors.percentage',
  invoicePrefix: 'billing.errors.invoicePrefix',
};

export interface BillingFieldError {
  key: string;
  params?: Record<string, unknown>;
}

/** Settings > Billing > Invoices: the shop's billing information and a sample invoice (MCBH-58). */
@Component({
  selector: 'app-billing-settings-form',
  imports: [ReactiveFormsModule, TranslatePipe, InvoicePreview],
  templateUrl: './billing-settings-form.html',
  styleUrl: './billing-settings-form.css',
})
export class BillingSettingsForm implements OnInit {
  private fb = inject(NonNullableFormBuilder);
  private billingService = inject(BillingSettingsService);

  readonly provinces = PROVINCES;

  private readonly rate = [
    Validators.required,
    Validators.min(0),
    Validators.max(100),
    maxDecimals(3),
  ];

  readonly form = this.fb.group({
    businessName: ['', [Validators.required, Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.email, Validators.maxLength(254)]],
    phone: ['', [Validators.required, Validators.pattern(BILLING_PHONE_PATTERN)]],
    street: ['', [Validators.required, Validators.maxLength(150)]],
    city: ['', [Validators.required, Validators.maxLength(80)]],
    province: [DEFAULT_BILLING_VALUES.province, [Validators.required]],
    postalCode: ['', [Validators.required, Validators.pattern(POSTAL_CODE_PATTERN)]],
    gstNumber: ['', [Validators.required, Validators.pattern(GST_NUMBER_PATTERN)]],
    qstNumber: ['', [Validators.required, Validators.pattern(QST_NUMBER_PATTERN)]],
    gstRate: this.fb.control<number | null>(DEFAULT_BILLING_VALUES.gstRate, this.rate),
    qstRate: this.fb.control<number | null>(DEFAULT_BILLING_VALUES.qstRate, this.rate),
    barberPercentage: this.fb.control<number | null>(null, [
      Validators.required,
      Validators.min(0),
      Validators.max(100),
      maxDecimals(2),
    ]),
    invoicePrefix: [
      DEFAULT_BILLING_VALUES.invoicePrefix,
      [Validators.required, Validators.pattern(INVOICE_PREFIX_PATTERN)],
    ],
    invoiceNote: ['', [Validators.maxLength(500)]],
  });

  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly savedMessage = signal(false);
  readonly formError = signal<string | null>(null);
  /** What the backend has; the preview shows this, not the unsaved form. */
  readonly settings = signal<ShopBillingSettings | null>(null);

  // Components are OnPush by default: this signal makes the template follow the form's state.
  private readonly formState = toSignal(this.form.events);

  readonly dirty = computed(() => {
    this.formState();
    return this.form.dirty;
  });

  /** The shop gets whatever the barber does not. */
  readonly shopPercentage = computed(() => {
    this.formState();
    const barber = this.form.controls.barberPercentage;
    return barber.valid && barber.value !== null ? +(100 - barber.value).toFixed(2) : null;
  });

  readonly errors = computed(() => {
    this.formState();
    const result: Partial<Record<FieldName, BillingFieldError>> = {};
    for (const name of Object.keys(this.form.controls) as FieldName[]) {
      const error = this.errorFor(name);
      if (error) result[name] = error;
    }
    return result;
  });

  ngOnInit(): void {
    this.billingService
      .get()
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (settings) => {
          if (settings) this.show(settings);
        },
        error: () => this.formError.set('billing.errors.load'),
      });
  }

  save(): void {
    this.savedMessage.set(false);
    this.formError.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.formError.set('billing.errors.invalid');
      return;
    }

    this.saving.set(true);
    this.billingService
      .save(this.toRequest())
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: (settings) => {
          this.show(settings);
          this.savedMessage.set(true);
        },
        error: (error: unknown) => {
          const apiError = readApiError(error);
          let placed = false;
          for (const field of Object.keys(apiError.fieldErrors)) {
            const control = this.form.get(field);
            if (!control) continue;
            control.setErrors({ server: true });
            control.markAsTouched();
            placed = true;
          }
          this.formError.set(placed ? 'billing.errors.invalid' : 'billing.errors.save');
        },
      });
  }

  private show(settings: ShopBillingSettings): void {
    this.settings.set(settings);
    const { shopPercentage, updatedAt, ...values } = settings;
    this.form.reset({ ...values, invoiceNote: values.invoiceNote ?? '' });
  }

  private toRequest(): ShopBillingSettingsRequest {
    const v = this.form.getRawValue();
    return {
      ...v,
      gstRate: v.gstRate!,
      qstRate: v.qstRate!,
      barberPercentage: v.barberPercentage!,
      invoiceNote: v.invoiceNote.trim() || null,
    };
  }

  private errorFor(name: FieldName): BillingFieldError | null {
    const control = this.form.controls[name];
    const errors = control.errors;
    if (!errors || !control.touched) return null;
    if (errors['required']) return { key: 'validation.required' };
    if (errors['email']) return { key: 'validation.email' };
    if (errors['maxlength']) {
      return { key: 'validation.maxLength', params: { max: errors['maxlength'].requiredLength } };
    }
    return { key: FORMAT_ERRORS[name] ?? 'validation.invalid' };
  }
}
