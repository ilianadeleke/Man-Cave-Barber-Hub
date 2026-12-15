import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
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
  readonly barbers = signal<ActiveBarber[]>([]);
  readonly loading = signal(true);
  readonly failed = signal(false);

  ngOnInit(): void {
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
