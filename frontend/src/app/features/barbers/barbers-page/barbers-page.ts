import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { AuthorizationService } from '../../../core/auth/authorization.service';
import { Card } from '../../../shared/components/card/card';
import { EmptyState } from '../../../shared/components/empty-state/empty-state';
import { LoadingState } from '../../../shared/components/loading-state/loading-state';
import { SectionHeading } from '../../../shared/components/section-heading/section-heading';
import { ActiveBarber, EmployeeApiClient } from '../../employees/services/employee-api-client';
import { BarberCard } from '../barber-card/barber-card';

@Component({
  imports: [TranslatePipe, RouterLink, SectionHeading, Card, EmptyState, LoadingState, BarberCard],
  selector: 'app-barbers-page',
  styleUrl: './barbers-page.css',
  templateUrl: './barbers-page.html',
})
export class BarbersPage implements OnInit {
  private readonly api = inject(EmployeeApiClient);
  private readonly authorization = inject(AuthorizationService);

  readonly barbers = signal<ActiveBarber[]>([]);
  readonly loading = signal(true);
  readonly failed = signal(false);

  /** Visitors and customers can book; admins and barbers cannot (same rule as the Services page). */
  readonly canBook = computed(() => {
    const state = this.authorization.state();
    return !state.authenticated || this.authorization.allows('/customer/book');
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.failed.set(false);
    this.api.getActiveBarbers().subscribe({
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
}
