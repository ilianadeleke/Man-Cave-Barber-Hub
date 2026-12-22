import {
  Component,
  DestroyRef,
  ElementRef,
  Injector,
  OnInit,
  afterNextRender,
  computed,
  inject,
  signal,
} from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import {
  BehaviorSubject,
  catchError,
  combineLatest,
  distinctUntilChanged,
  map,
  of,
  switchMap,
  tap,
} from 'rxjs';
import { EmptyState } from '../../../shared/components/empty-state/empty-state';
import { LoadingState } from '../../../shared/components/loading-state/loading-state';
import { SectionHeading } from '../../../shared/components/section-heading/section-heading';
import { BarberCard } from '../../barbers/barber-card/barber-card';
import { ActiveBarber, EmployeeApiClient } from '../../employees/services/employee-api-client';
import { NO_PREFERENCE } from '../slots/slot.models';
import { TimeStep } from '../time-step/time-step';

export { NO_PREFERENCE } from '../slots/slot.models';

@Component({
  imports: [
    TranslatePipe,
    RouterLink,
    SectionHeading,
    EmptyState,
    LoadingState,
    BarberCard,
    TimeStep,
  ],
  selector: 'app-booking-page',
  styleUrl: './booking-page.css',
  templateUrl: './booking-page.html',
})
export class BookingPage implements OnInit {
  private readonly api = inject(EmployeeApiClient);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly host: HTMLElement = inject(ElementRef<HTMLElement>).nativeElement;
  private readonly injector = inject(Injector);
  private readonly retry$ = new BehaviorSubject<void>(undefined);

  protected readonly NO_PREFERENCE = NO_PREFERENCE;
  readonly serviceId = signal<string | null>(null);
  readonly barbers = signal<ActiveBarber[]>([]);
  readonly selected = signal<string | null>(null);
  readonly loading = signal(true);
  readonly failed = signal(false);

  private readonly urlBarberId = toSignal(
    this.route.queryParamMap.pipe(map((params) => params.get('barberId'))),
    { initialValue: null },
  );

  // Step 3 opens once Continue has put a barber from the list (or "any") in the URL.
  readonly confirmedBarberId = computed(() => {
    const id = this.urlBarberId();
    if (!id || this.loading() || this.failed() || this.barbers().length === 0) return null;
    return id === NO_PREFERENCE || this.barbers().some((b) => b.barberId === id) ? id : null;
  });
  // Null for "No preference".
  readonly confirmedBarberName = computed(() => {
    const barber = this.barbers().find((b) => b.barberId === this.confirmedBarberId());
    return barber ? `${barber.firstName} ${barber.lastName}` : null;
  });

  ngOnInit(): void {
    // Listen to the URL instead of reading it once: going from ?serviceId=A to ?serviceId=B
    // reuses this component, so a snapshot would keep showing A's barbers.
    const serviceId$ = this.route.queryParamMap.pipe(
      map((params) => params.get('serviceId')),
      distinctUntilChanged(), // adding barberId on Continue must not reload the list
    );

    combineLatest([serviceId$, this.retry$])
      .pipe(
        tap(([serviceId]) => {
          this.serviceId.set(serviceId);
          this.barbers.set([]);
          this.failed.set(false);
          this.loading.set(!!serviceId);
        }),
        // switchMap cancels the previous request, so a slow answer for A can't overwrite B.
        switchMap(([serviceId]) =>
          serviceId
            ? this.api.getActiveBarbers(serviceId).pipe(catchError(() => of(null)))
            : of([] as ActiveBarber[]),
        ),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((barbers) => {
        this.loading.set(false);
        if (barbers === null) {
          this.failed.set(true);
          return;
        }
        this.barbers.set(barbers);
        this.selected.set(this.validBarberId(barbers));
      });
  }

  /** Keeps ?barberId= only if it is "any" or a barber in the list just loaded. */
  private validBarberId(barbers: ActiveBarber[]): string | null {
    const requested = this.route.snapshot.queryParamMap.get('barberId');
    if (!requested) return null;
    if (requested === NO_PREFERENCE || barbers.some((b) => b.barberId === requested))
      return requested;
    // Stale or invalid id (barber left, other service, typo): drop it from the URL too.
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { barberId: null },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
    return null;
  }

  retry(): void {
    this.retry$.next();
  }

  select(barberId: string): void {
    this.selected.set(barberId);
  }

  continue(): void {
    void this.router
      .navigate([], {
        relativeTo: this.route,
        queryParams: { barberId: this.selected() },
        queryParamsHandling: 'merge',
      })
      .then(() => this.focusAfterRender('#booking-date'));
  }

  // Back to step 2; the barber stays selected in the list.
  changeBarber(): void {
    void this.router
      .navigate([], {
        relativeTo: this.route,
        queryParams: { barberId: null, date: null, time: null, slotBarberId: null },
        queryParamsHandling: 'merge',
      })
      .then(() => this.focusAfterRender('input[name="barber"]:checked', 'input[name="barber"]'));
  }

  private focusAfterRender(...selectors: string[]): void {
    afterNextRender(
      () => {
        const target = selectors
          .map((selector) => this.host.querySelector<HTMLElement>(selector))
          .find((element) => element !== null);
        target?.focus();
      },
      { injector: this.injector },
    );
  }
}
