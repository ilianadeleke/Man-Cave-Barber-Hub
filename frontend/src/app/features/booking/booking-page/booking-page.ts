import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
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

export const NO_PREFERENCE = 'any';

@Component({
  imports: [TranslatePipe, RouterLink, SectionHeading, EmptyState, LoadingState, BarberCard],
  selector: 'app-booking-page',
  styleUrl: './booking-page.css',
  templateUrl: './booking-page.html',
})
export class BookingPage implements OnInit {
  private readonly api = inject(EmployeeApiClient);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly retry$ = new BehaviorSubject<void>(undefined);

  protected readonly NO_PREFERENCE = NO_PREFERENCE;
  readonly serviceId = signal<string | null>(null);
  readonly barbers = signal<ActiveBarber[]>([]);
  readonly selected = signal<string | null>(null);
  readonly loading = signal(true);
  readonly failed = signal(false);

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
    this.router.navigate([], {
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
    this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { barberId: this.selected() },
      queryParamsHandling: 'merge',
    });
    // CUST-03 (MCBH-25) shows the time slots for this barber from here.
  }
}
