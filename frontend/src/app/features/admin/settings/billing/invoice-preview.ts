import { formatNumber } from '@angular/common';
import { Component, computed, inject, input } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { LanguageService } from '../../../../core/i18n/language.service';
import { LocalCurrencyPipe } from '../../../../shared/pipes/local-currency.pipe';
import { LocalDatePipe } from '../../../../shared/pipes/local-date.pipe';
import { StoredBillingSettings, formatPhone } from './billing-settings.models';
import { calculateInvoice, invoiceNumber } from './invoice-math';

/** Sample service used for the preview: a $35.00 haircut (Figma "Invoice PDF INV-1049"). */
export const SAMPLE_PRICE = 35;
export const SAMPLE_SEQUENCE = 1000;

/** A sample invoice built from the saved billing information. */
@Component({
  selector: 'app-invoice-preview',
  imports: [TranslatePipe, LocalCurrencyPipe, LocalDatePipe],
  templateUrl: './invoice-preview.html',
  styleUrl: './invoice-preview.css',
})
export class InvoicePreview {
  private language = inject(LanguageService);

  readonly settings = input.required<StoredBillingSettings>();

  readonly today = new Date().toISOString();
  readonly totals = computed(() => calculateInvoice(SAMPLE_PRICE, this.settings()));
  readonly number = computed(() => invoiceNumber(this.settings().invoicePrefix, SAMPLE_SEQUENCE));
  readonly phone = computed(() => formatPhone(this.settings().phone));

  /** 9.975 -> "9.975" in English, "9,975" in French. */
  percent(value: number): string {
    return formatNumber(value, this.language.locale(), '1.0-3');
  }
}
