import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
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

  protected readonly NO_PREFERENCE = NO_PREFERENCE;
  readonly serviceId = signal<string | null>(null);
  readonly barbers = signal<ActiveBarber[]>([]);
  readonly selected = signal<string | null>(null);
  readonly loading = signal(true);
  readonly failed = signal(false);

  ngOnInit(): void {
    const params = this.route.snapshot.queryParamMap;
    this.serviceId.set(params.get('serviceId'));
    this.selected.set(params.get('barberId'));

    if (!this.serviceId()) {
      this.loading.set(false);
      return;
    }
    this.api.getActiveBarbers(this.serviceId()!).subscribe({
      next: (barbers) => {
        this.barbers.set(barbers);
        this.loading.set(false);
      },
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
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
