import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { finalize } from 'rxjs';
import { ShopInfoService } from '../../../../core/billing/shop-info.service';
import { applyApiFieldErrors, fieldError, readApiError } from '../../../../core/auth/form-errors';
import { AppValidators } from '../../../../core/validation/app-validators';
import { FormInput } from '../../../../shared/components/form-input/form-input';
import {
  DEFAULT_BILLING_VALUES,
  GST_NUMBER_PATTERN,
  INVOICE_PREFIX_PATTERN,
  POSTAL_CODE_PATTERN,
  PROVINCES,
  QST_NUMBER_PATTERN,
  ShopBillingSettingsRequest,
  StoredBillingSettings,
  formatPhone,
  isComplete,
  maxDecimals,
  phoneNumber,
} from './billing-settings.models';
import { BillingSettingsService } from './billing-settings.service';
import { InvoicePreview } from './invoice-preview';

/** Settings > Billing > Invoices: the shop's billing information and a sample invoice (MCBH-58). */
@Component({
  selector: 'app-billing-settings-form',
  imports: [ReactiveFormsModule, TranslatePipe, InvoicePreview, FormInput],
  templateUrl: './billing-settings-form.html',
  styleUrl: './billing-settings-form.css',
})
export class BillingSettingsForm implements OnInit {
  private fb = inject(NonNullableFormBuilder);
  private billingService = inject(BillingSettingsService);
  private shopInfo = inject(ShopInfoService);

  readonly provinces = PROVINCES;

  private readonly rate = [
    Validators.required,
    Validators.min(0),
    Validators.max(100),
    maxDecimals(3),
  ];

  readonly form = this.fb.group({
    businessName: ['', [AppValidators.notBlank, Validators.maxLength(100)]],
    email: ['', [AppValidators.notBlank, AppValidators.email, Validators.maxLength(254)]],
    phone: ['', [Validators.required, phoneNumber()]],
    street: ['', [AppValidators.notBlank, Validators.maxLength(150)]],
    city: ['', [AppValidators.notBlank, Validators.maxLength(80)]],
    province: [DEFAULT_BILLING_VALUES.province, [Validators.required]],
    postalCode: ['', [Validators.required, Validators.pattern(POSTAL_CODE_PATTERN)]],
    gstNumber: ['', [Validators.required, Validators.pattern(GST_NUMBER_PATTERN)]],
    qstNumber: ['', [Validators.required, Validators.pattern(QST_NUMBER_PATTERN)]],
    gstRate: this.fb.control<number | null>(DEFAULT_BILLING_VALUES.gstRate, this.rate),
    qstRate: this.fb.control<number | null>(DEFAULT_BILLING_VALUES.qstRate, this.rate),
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
  readonly settings = signal<StoredBillingSettings | null>(null);
  readonly incomplete = computed(() => {
    const settings = this.settings();
    return !!settings && !isComplete(settings);
  });

  // Components are OnPush by default: this signal makes the template follow the form's state.
  private readonly formState = toSignal(this.form.events);

  readonly dirty = computed(() => {
    this.formState();
    return this.form.dirty;
  });

  // Only the province <select> needs this: app-form-input shows its own errors.
  readonly provinceError = computed(() => {
    this.formState();
    return fieldError(this.form.controls.province);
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
          this.shopInfo.set(settings);
          this.savedMessage.set(true);
        },
        error: (error: unknown) => {
          const apiError = readApiError(error);
          const placed = applyApiFieldErrors(this.form, apiError, {});
          this.formError.set(placed ? 'billing.errors.invalid' : 'billing.errors.save');
        },
      });
  }

  private show(settings: StoredBillingSettings): void {
    this.settings.set(settings);
    const { updatedAt, ...values } = settings;
    this.form.reset({
      ...values,
      email: values.email ?? '',
      phone: formatPhone(values.phone),
      gstNumber: values.gstNumber ?? '',
      qstNumber: values.qstNumber ?? '',
      invoiceNote: values.invoiceNote ?? '',
    });
  }

  private toRequest(): ShopBillingSettingsRequest {
    const v = this.form.getRawValue();
    const gstRate = v.gstRate;
    const qstRate = v.qstRate;

    if (gstRate === null || qstRate === null) {
      throw new Error('Billing rates are required');
    }

    return {
      ...v,
      gstRate,
      qstRate,
      invoiceNote: v.invoiceNote.trim() || null,
    };
  }
}
