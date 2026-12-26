import { formatNumber } from '@angular/common';
import { Component, computed, inject, input, output } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { ShopInfoService } from '../../../core/billing/shop-info.service';
import { TaxRates } from '../../../core/billing/tax-rates.service';
import { LanguageService } from '../../../core/i18n/language.service';
import { LocalCurrencyPipe } from '../../../shared/pipes/local-currency.pipe';
import { LocalDatePipe } from '../../../shared/pipes/local-date.pipe';
import { PriceSummary } from '../booking.logic';
import { Slot, displayDate } from '../slots/slot.models';

export interface SummaryView {
  serviceName: string | null;
  durationMinutes: number | null;
  barberName: string | null; // null: no barber chosen yet
  anyBarber: boolean; // "No preference" chosen and no time yet
  barberPhoto: string | null;
  barberInitials: string | null;
  date: string | null;
  slot: Slot | null;
  price: PriceSummary | null;
  rates: TaxRates | null;
}

export type ConfirmState =
  { status: 'idle' } | { status: 'saving' } | { status: 'error'; messageKey: string };

// The dark "Booking summary" card: what will be booked, the price with taxes, and Confirm.
@Component({
  selector: 'app-booking-summary',
  imports: [TranslatePipe, LocalCurrencyPipe, LocalDatePipe],
  templateUrl: './booking-summary.html',
  styleUrl: './booking-summary.css',
})
export class BookingSummary {
  private readonly language = inject(LanguageService);
  protected readonly shop = inject(ShopInfoService);

  readonly view = input.required<SummaryView>();
  readonly state = input.required<ConfirmState>();
  readonly canConfirm = input.required<boolean>();
  readonly confirmed = output<void>();
  readonly cleared = output<void>();

  protected readonly displayDate = displayDate;

  readonly errorKey = computed(() => {
    const state = this.state();
    return state.status === 'error' ? state.messageKey : null;
  });

  readonly saving = computed(() => this.state().status === 'saving');

  rate(value: number): string {
    return formatNumber(value, this.language.locale(), '1.0-3');
  }
}
