import { Component, computed, effect, inject, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, ParamMap, Router } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { Observable, catchError, map, of, startWith, switchMap, tap } from 'rxjs';
import { TaxRatesService } from '../../../core/billing/tax-rates.service';
import { CatalogService } from '../../../core/catalog/catalog.service';
import { LoadingState } from '../../../shared/components/loading-state/loading-state';
import { LocalCurrencyPipe } from '../../../shared/pipes/local-currency.pipe';
import { LocalDatePipe } from '../../../shared/pipes/local-date.pipe';
import { shopToday } from '../../barber/availability/availability.models';
import { ActiveBarber, EmployeeApiClient } from '../../employees/services/employee-api-client';
import { BookingSummary, ConfirmState, SummaryView } from '../booking-summary/booking-summary';
import {
  TimeChoice,
  dayStatus,
  isMorning,
  priceSummary,
  slotAt,
  slotsFor,
  timeChoices,
} from '../booking.logic';
import { SlotApiService } from '../slots/slot-api.service';
import {
  DaySlots,
  NO_PREFERENCE,
  Slot,
  WeekSlots,
  addDays,
  displayDate,
  isIsoDate,
  mondayOf,
} from '../slots/slot.models';

export { NO_PREFERENCE } from '../slots/slot.models';

type Load<T> = { status: 'loading' } | { status: 'failed' } | { status: 'loaded'; value: T };

const LOADING = { status: 'loading' } as const;

function load<T>(source: Observable<T>): Observable<Load<T>> {
  return source.pipe(
    map((value): Load<T> => ({ status: 'loaded', value })),
    catchError(() => of<Load<T>>({ status: 'failed' })),
    startWith<Load<T>>({ status: 'loading' }),
  );
}

// CUST-04a: the whole booking on one page. Every choice can be changed until Confirm; the URL keeps
// them (serviceId, barberId, date, time) so a refresh or a link from the services page keeps them too.
@Component({
  selector: 'app-booking-page',
  imports: [TranslatePipe, LoadingState, LocalCurrencyPipe, LocalDatePipe, BookingSummary],
  templateUrl: './booking-page.html',
  styleUrl: './booking-page.css',
})
export class BookingPage {
  private readonly catalog = inject(CatalogService);
  private readonly barbersApi = inject(EmployeeApiClient);
  private readonly slotsApi = inject(SlotApiService);
  private readonly taxRatesApi = inject(TaxRatesService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  protected readonly today = shopToday();
  protected readonly noPreference = NO_PREFERENCE;
  protected readonly displayDate = displayDate;

  private readonly params = this.route.snapshot.queryParamMap;
  readonly serviceId = signal(this.params.get('serviceId'));
  readonly barberId = signal(this.params.get('barberId'));
  readonly date = signal(this.dateFromUrl());
  readonly weekStart = signal(mondayOf(this.date() ?? this.today));
  readonly slot = signal<Slot | null>(null);
  readonly timeGone = signal(false);
  readonly confirmState = signal<ConfirmState>({ status: 'idle' });
  // From the URL, applied once the week it belongs to is loaded.
  private pendingTime = pendingTimeFrom(this.params);

  private readonly servicesAttempt = signal(0);
  private readonly barbersAttempt = signal(0);
  private readonly weekAttempt = signal(0);

  readonly services = toSignal(
    toObservable(this.servicesAttempt).pipe(
      switchMap(() => load(this.catalog.getActiveServices())),
    ),
    { initialValue: LOADING },
  );
  readonly allBarbers = toSignal(
    toObservable(this.barbersAttempt).pipe(
      switchMap(() => load(this.barbersApi.getActiveBarbers())),
    ),
    { initialValue: LOADING },
  );
  readonly taxRates = toSignal(this.taxRatesApi.getTaxRates().pipe(catchError(() => of(null))), {
    initialValue: null,
  });

  private readonly weekRequest = computed(() => ({
    serviceId: this.serviceId(),
    from: this.weekStart(),
    attempt: this.weekAttempt(),
  }));
  readonly week = toSignal(
    toObservable(this.weekRequest).pipe(
      switchMap(({ serviceId, from }) =>
        serviceId
          ? load(this.slotsApi.getWeek(serviceId, from)).pipe(
              tap((state) => {
                if (state.status === 'loaded') this.afterWeekLoaded(state.value);
              }),
            )
          : of<Load<WeekSlots> | null>(null),
      ),
    ),
    { initialValue: null },
  );

  readonly serviceList = computed(() => {
    const services = this.services();
    return services.status === 'loaded' ? services.value : [];
  });

  readonly service = computed(() => {
    const services = this.services();
    if (services.status !== 'loaded') return null;
    return services.value.find((s) => s.serviceId === this.serviceId()) ?? null;
  });

  // Only the barbers who offer the chosen service.
  readonly barbers = computed(() => {
    const barbers = this.allBarbers();
    const serviceId = this.serviceId();
    if (barbers.status !== 'loaded' || !serviceId) return [];
    return barbers.value.filter((b) => b.serviceIds.includes(serviceId));
  });

  // Before a barber is picked, days and times are shown for everyone.
  readonly barberFilter = computed(() => this.barberId() ?? NO_PREFERENCE);

  readonly weekData = computed(() => {
    const week = this.week();
    return week?.status === 'loaded' ? week.value : null;
  });

  readonly days = computed(() => {
    const week = this.weekData();
    if (!week) return [];
    return week.days.map((day) => ({
      date: day.date,
      status: dayStatus(day, this.barberFilter(), this.today),
    }));
  });

  readonly selectedDay = computed<DaySlots | null>(
    () => this.weekData()?.days.find((d) => d.date === this.date()) ?? null,
  );

  readonly times = computed(() => {
    const week = this.weekData();
    const day = this.selectedDay();
    if (!week || !day) return null;
    const choices = timeChoices(
      day,
      this.barberFilter(),
      week.durationMinutes,
      week.stepMinutes,
    ).map((choice) => ({ ...choice, at: displayDate(day.date, choice.time) }));
    return {
      morning: choices.filter((c) => isMorning(c.time)),
      afternoon: choices.filter((c) => !isMorning(c.time)),
    };
  });

  readonly canGoBack = computed(() => this.weekStart() > mondayOf(this.today));

  readonly summary = computed<SummaryView>(() => {
    const service = this.service();
    const slot = this.slot();
    const barber = this.barberFor(slot?.barberId ?? this.barberId());
    const rates = this.taxRates();
    return {
      serviceName: service?.name ?? null,
      durationMinutes: service?.durationMinutes ?? null,
      barberName: slot?.barberName ?? (barber ? fullName(barber) : null),
      anyBarber: !slot && this.barberId() === NO_PREFERENCE,
      barberPhoto: barber?.profilePhotoUrl ?? null,
      barberInitials: barber ? initials(barber) : null,
      date: this.date(),
      slot,
      price: service ? priceSummary(service.price, rates) : null,
      rates,
    };
  });

  readonly canConfirm = computed(
    () => !!this.service() && !!this.slot() && this.confirmState().status !== 'saving',
  );

  constructor() {
    // Keeps the URL in step with the choices, without adding history entries.
    effect(() => {
      const slot = this.slot();
      void this.router.navigate([], {
        relativeTo: this.route,
        queryParams: {
          serviceId: this.serviceId(),
          barberId: this.barberId(),
          date: this.date(),
          time: slot?.startTime ?? null,
          slotBarberId: slot && this.barberId() === NO_PREFERENCE ? slot.barberId : null,
        },
        replaceUrl: true,
      });
    });
  }

  chooseService(serviceId: string): void {
    this.serviceId.set(serviceId);
    this.confirmState.set({ status: 'idle' });
    const barberId = this.barberId();
    const barbers = this.allBarbers();
    // A barber who doesn't offer the new service can't stay chosen.
    if (
      barberId &&
      barberId !== NO_PREFERENCE &&
      barbers.status === 'loaded' &&
      !barbers.value.some((b) => b.barberId === barberId && b.serviceIds.includes(serviceId))
    ) {
      this.barberId.set(null);
    }
    // The time is checked again when the week for the new service arrives (afterWeekLoaded).
  }

  chooseBarber(barberId: string): void {
    this.barberId.set(barberId);
    this.confirmState.set({ status: 'idle' });
    this.keepTimeIfStillFree();
  }

  chooseDate(date: string): void {
    this.date.set(date);
    this.slot.set(null);
    this.timeGone.set(false);
    this.confirmState.set({ status: 'idle' });
  }

  chooseTime(time: string): void {
    const day = this.selectedDay();
    if (!day) return;
    if (!this.barberId()) this.barberId.set(NO_PREFERENCE);
    this.slot.set(slotAt(day, this.barberFilter(), time));
    this.timeGone.set(false);
    this.confirmState.set({ status: 'idle' });
  }

  previousWeek(): void {
    if (this.canGoBack()) this.weekStart.update((start) => addDays(start, -7));
  }

  nextWeek(): void {
    this.weekStart.update((start) => addDays(start, 7));
  }

  retryServices(): void {
    this.servicesAttempt.update((n) => n + 1);
  }

  retryBarbers(): void {
    this.barbersAttempt.update((n) => n + 1);
  }

  retryWeek(): void {
    this.weekAttempt.update((n) => n + 1);
  }

  clear(): void {
    this.serviceId.set(null);
    this.barberId.set(null);
    this.date.set(null);
    this.slot.set(null);
    this.pendingTime = null;
    this.timeGone.set(false);
    this.confirmState.set({ status: 'idle' });
  }

  // The appointment is saved here, and only here.
  confirm(): void {
    const service = this.service();
    const slot = this.slot();
    const date = this.date();
    if (!service || !slot || !date || this.confirmState().status === 'saving') return;

    this.confirmState.set({ status: 'saving' });
    this.slotsApi
      .book({
        serviceId: service.serviceId,
        barberId: slot.barberId,
        date,
        startTime: slot.startTime,
      })
      .subscribe({
        next: (appointment) =>
          void this.router.navigate(['/customer/book/confirmed', appointment.appointmentId]),
        // Every choice stays, so the customer can pick another time or try again.
        error: () =>
          this.confirmState.set({ status: 'error', messageKey: 'booking.errors.saveFailed' }),
      });
  }

  isChosenTime(choice: TimeChoice): boolean {
    return this.slot()?.startTime === choice.time;
  }

  // The barber's first free time on the chosen day, shown as "Next: 10:00 a.m." on their card.
  nextTimeFor(barberId: string): Date | null {
    const day = this.selectedDay();
    const time = day ? slotsFor(day, barberId)[0]?.startTime : undefined;
    return day && time ? displayDate(day.date, time) : null;
  }

  initialsOf(barber: ActiveBarber): string {
    return initials(barber);
  }

  private afterWeekLoaded(week: WeekSlots): void {
    const pending = this.pendingTime;
    const day = week.days.find((d) => d.date === this.date());
    if (pending && day) {
      this.pendingTime = null;
      const filter = this.barberId() ?? NO_PREFERENCE;
      this.slot.set(slotAt(day, filter, pending.time, pending.barberId ?? undefined));
      return;
    }
    if (!this.date()) {
      // Open on the first day with a free time, so the customer sees times right away.
      const firstOpen = week.days.find(
        (d) => dayStatus(d, this.barberId() ?? NO_PREFERENCE, this.today) === 'open',
      );
      if (firstOpen) this.date.set(firstOpen.date);
      return;
    }
    this.keepTimeIfStillFree(day);
  }

  // After the service or barber changes, keep the chosen time when it's still free.
  private keepTimeIfStillFree(day = this.selectedDay()): void {
    const slot = this.slot();
    if (!slot || !day) return;
    const still = slotAt(day, this.barberFilter(), slot.startTime, slot.barberId);
    this.slot.set(still);
    this.timeGone.set(!still);
  }

  private barberFor(barberId: string | null): ActiveBarber | null {
    const barbers = this.allBarbers();
    if (!barberId || barbers.status !== 'loaded') return null;
    return barbers.value.find((b) => b.barberId === barberId) ?? null;
  }

  private dateFromUrl(): string | null {
    const date = this.route.snapshot.queryParamMap.get('date');
    return isIsoDate(date) && date >= shopToday() ? date : null;
  }
}

function pendingTimeFrom(params: ParamMap): { time: string; barberId: string | null } | null {
  const time = params.get('time');
  return time ? { time, barberId: params.get('slotBarberId') } : null;
}

function fullName(barber: ActiveBarber): string {
  return `${barber.firstName} ${barber.lastName}`;
}

function initials(barber: ActiveBarber): string {
  return `${barber.firstName.charAt(0)}${barber.lastName.charAt(0)}`.toUpperCase();
}
