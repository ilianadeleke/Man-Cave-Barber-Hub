import { Component, computed, inject, input, signal } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { catchError, map, of, startWith, switchMap, tap } from 'rxjs';
import { EmptyState } from '../../../shared/components/empty-state/empty-state';
import { FormField } from '../../../shared/components/form-field/form-field';
import { LoadingState } from '../../../shared/components/loading-state/loading-state';
import { LocalDatePipe } from '../../../shared/pipes/local-date.pipe';
import { shopToday } from '../../barber/availability/availability.models';
import { SlotApiService } from '../slots/slot-api.service';
import {
  NO_PREFERENCE,
  Slot,
  SlotsResponse,
  addDays,
  displayDate,
  groupByBarber,
  isIsoDate,
} from '../slots/slot.models';

type SlotsState =
  { status: 'loading' } | { status: 'failed' } | { status: 'loaded'; response: SlotsResponse };

// Step 3 of /book (CUST-03): the customer picks a date, then one of the free times.
@Component({
  selector: 'app-booking-time-step',
  imports: [TranslatePipe, EmptyState, FormField, LoadingState, LocalDatePipe],
  templateUrl: './time-step.html',
  styleUrl: './time-step.css',
})
export class TimeStep {
  private readonly api = inject(SlotApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);

  readonly serviceId = input.required<string>();
  // A barber id, or NO_PREFERENCE.
  readonly barberId = input.required<string>();

  protected readonly today = shopToday();
  protected readonly displayDate = displayDate;
  readonly date = signal(this.dateFromUrl());
  readonly selected = signal<Slot | null>(null);
  private readonly attempt = signal(0);

  private readonly request = computed(() => ({
    serviceId: this.serviceId(),
    barberId: this.barberId(),
    date: this.date(),
    attempt: this.attempt(),
  }));

  // switchMap drops the answer for a date the customer already left.
  readonly state = toSignal(
    toObservable(this.request).pipe(
      switchMap(({ serviceId, barberId, date }) =>
        this.api.getFreeSlots(serviceId, barberId === NO_PREFERENCE ? null : barberId, date).pipe(
          tap((response) => this.selected.set(this.slotFromUrl(response))),
          map((response): SlotsState => ({ status: 'loaded', response })),
          catchError(() => of<SlotsState>({ status: 'failed' })),
          startWith<SlotsState>({ status: 'loading' }),
        ),
      ),
    ),
    { initialValue: { status: 'loading' } },
  );

  readonly noPreference = computed(() => this.barberId() === NO_PREFERENCE);
  readonly groups = computed(() => {
    const state = this.state();
    return state.status === 'loaded' ? groupByBarber(state.response.slots) : [];
  });
  readonly response = computed(() => {
    const state = this.state();
    return state.status === 'loaded' ? state.response : null;
  });

  changeDate(value: string): void {
    const date = isIsoDate(value) && value >= this.today ? value : this.today;
    this.date.set(date);
    this.selected.set(null);
    this.updateUrl({ date, time: null, slotBarberId: null }, true);
  }

  previousDay(): void {
    this.changeDate(addDays(this.date(), -1));
  }

  nextDay(): void {
    this.changeDate(addDays(this.date(), 1));
  }

  retry(): void {
    this.attempt.update((n) => n + 1);
  }

  choose(slot: Slot): void {
    this.selected.set(slot);
  }

  isSelected(slot: Slot): boolean {
    const selected = this.selected();
    return selected?.barberId === slot.barberId && selected.startTime === slot.startTime;
  }

  continue(): void {
    const slot = this.selected();
    if (!slot) return;
    // CUST-04 shows the confirmation for these query params.
    this.updateUrl({ date: this.date(), time: slot.startTime, slotBarberId: slot.barberId }, false);
  }

  private updateUrl(queryParams: Record<string, string | null>, replaceUrl: boolean): void {
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams,
      queryParamsHandling: 'merge',
      replaceUrl,
    });
  }

  private dateFromUrl(): string {
    const date = this.route.snapshot.queryParamMap.get('date');
    return isIsoDate(date) && date >= this.today ? date : this.today;
  }

  // Coming back to this step keeps the time picked before, if it is still free.
  private slotFromUrl(response: SlotsResponse): Slot | null {
    const params = this.route.snapshot.queryParamMap;
    return (
      response.slots.find(
        (slot) =>
          slot.startTime === params.get('time') && slot.barberId === params.get('slotBarberId'),
      ) ?? null
    );
  }
}
