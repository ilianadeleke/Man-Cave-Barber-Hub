import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { catchError, combineLatest, map, of, startWith, switchMap } from 'rxjs';
import { AccountService } from '../../../core/auth/account.service';
import {
  InvoiceDelivery,
  InvoiceDeliveryService,
} from '../../../core/billing/invoice-delivery.service';
import { ShopInfoService } from '../../../core/billing/shop-info.service';
import { TaxRatesService } from '../../../core/billing/tax-rates.service';
import { EmptyState } from '../../../shared/components/empty-state/empty-state';
import { LoadingState } from '../../../shared/components/loading-state/loading-state';
import { LocalCurrencyPipe } from '../../../shared/pipes/local-currency.pipe';
import { LocalDatePipe } from '../../../shared/pipes/local-date.pipe';
import { EmployeeApiClient } from '../../employees/services/employee-api-client';
import { priceSummary } from '../booking.logic';
import { SlotApiService } from '../slots/slot-api.service';
import { Appointment, displayDate } from '../slots/slot.models';

type ConfirmationState =
  | { status: 'loading' }
  | { status: 'notFound' }
  | { status: 'failed' }
  | { status: 'loaded'; appointment: Appointment };

type InvoiceNotice =
  { status: 'sending' | 'sent'; invoice: InvoiceDelivery } | { status: 'notSent' };

function invoiceNotice(invoice: InvoiceDelivery): InvoiceNotice {
  if (invoice.emailStatus === 'FAILED') return { status: 'notSent' };
  return { status: invoice.emailStatus === 'SENT' ? 'sent' : 'sending', invoice };
}

// CUST-04a: shown after Confirm. It reads the appointment again, so a refresh or a shared link works.
@Component({
  selector: 'app-booking-confirmation',
  imports: [TranslatePipe, RouterLink, LoadingState, EmptyState, LocalCurrencyPipe, LocalDatePipe],
  templateUrl: './booking-confirmation.html',
  styleUrl: './booking-confirmation.css',
})
export class BookingConfirmation {
  private readonly slotsApi = inject(SlotApiService);
  private readonly account = inject(AccountService);
  private readonly barbersApi = inject(EmployeeApiClient);
  private readonly taxRatesApi = inject(TaxRatesService);
  private readonly invoicesApi = inject(InvoiceDeliveryService);
  private readonly route = inject(ActivatedRoute);
  protected readonly shop = inject(ShopInfoService);

  private readonly attempt = signal(0);

  readonly state = toSignal(
    combineLatest([this.route.paramMap, toObservable(this.attempt)]).pipe(
      switchMap(([params]) =>
        this.slotsApi.getAppointment(params.get('appointmentId') ?? '').pipe(
          map((appointment): ConfirmationState => ({ status: 'loaded', appointment })),
          catchError((error: unknown) =>
            of<ConfirmationState>({
              status:
                error instanceof HttpErrorResponse && [400, 404].includes(error.status)
                  ? 'notFound'
                  : 'failed',
            }),
          ),
          startWith<ConfirmationState>({ status: 'loading' }),
        ),
      ),
    ),
    { initialValue: { status: 'loading' } },
  );

  // Nice to have: without them the page shows no name, initials instead of a photo, the price before tax.
  readonly firstName = toSignal(
    this.account.getMyProfile().pipe(
      map((profile) => profile.firstName),
      catchError(() => of(null)),
    ),
    { initialValue: null },
  );
  private readonly photos = toSignal(
    this.barbersApi.getActiveBarbers().pipe(
      map((barbers) => new Map(barbers.map((b) => [b.barberId, b.profilePhotoUrl]))),
      catchError(() => of(new Map<string, string | null>())),
    ),
    { initialValue: new Map<string, string | null>() },
  );
  private readonly taxRates = toSignal(
    this.taxRatesApi.getTaxRates().pipe(catchError(() => of(null))),
    { initialValue: null },
  );

  readonly invoiceNotice = toSignal(
    toObservable(this.state).pipe(
      switchMap((state) =>
        state.status === 'loaded'
          ? this.invoicesApi.watch(state.appointment.appointmentId).pipe(
              map(invoiceNotice),
              catchError((error: unknown) =>
                of<InvoiceNotice | null>(
                  error instanceof HttpErrorResponse && error.status === 404
                    ? { status: 'notSent' }
                    : null,
                ),
              ),
            )
          : of(null),
      ),
    ),
    { initialValue: null },
  );

  readonly view = computed(() => {
    const state = this.state();
    if (state.status !== 'loaded') return null;
    const appointment = state.appointment;
    return {
      ...appointment,
      day: displayDate(appointment.date),
      start: displayDate(appointment.date, appointment.startTime),
      photo: this.photos().get(appointment.barberId) ?? null,
      initials: appointment.barberName
        .split(' ')
        .map((part) => part.charAt(0))
        .join('')
        .slice(0, 2)
        .toUpperCase(),
      total: priceSummary(appointment.price, this.taxRates()),
    };
  });

  retry(): void {
    this.attempt.update((n) => n + 1);
  }
}
