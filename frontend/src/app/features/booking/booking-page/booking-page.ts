import { Component, OnInit, inject, signal } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { ActiveBarber, EmployeeApiClient } from '../../employees/services/employee-api-client';

@Component({
  imports: [TranslatePipe],
  selector: 'app-booking-page',
  styleUrl: './booking-page.css',
  templateUrl: './booking-page.html',
})
export class BookingPage implements OnInit {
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
