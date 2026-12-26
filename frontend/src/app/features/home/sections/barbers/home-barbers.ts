import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { catchError, forkJoin, of } from 'rxjs';
import { BarberService } from '../../../../core/catalog/catalog.models';
import { CatalogService } from '../../../../core/catalog/catalog.service';
import { ActiveBarber, EmployeeApiClient } from '../../../employees/services/employee-api-client';
import { HomeMediaService } from '../../home-media.service';
import { HomeCarousel } from '../carousel/home-carousel';
import { BarberAvatar } from '../../../../shared/components/barber-avatar/barber-avatar';

export const MAX_TAGS = 2;

@Component({
  imports: [RouterLink, TranslatePipe, BarberAvatar, HomeCarousel],
  selector: 'app-home-barbers',
  styleUrls: ['../home-section.css', './home-barbers.css'],
  templateUrl: './home-barbers.html',
})
export class HomeBarbers implements OnInit {
  private readonly api = inject(EmployeeApiClient);
  private readonly catalog = inject(CatalogService);
  readonly media = inject(HomeMediaService);

  readonly bookLink = input<string | null>(null);

  readonly barbers = signal<ActiveBarber[]>([]);
  private readonly services = signal<BarberService[]>([]);
  readonly loading = signal(true);
  readonly failed = signal(false);

  private readonly serviceNames = computed(
    () => new Map(this.services().map((s) => [s.serviceId, s.name])),
  );

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.failed.set(false);
    forkJoin({
      barbers: this.api.getActiveBarbers(),
      services: this.catalog.getActiveServices().pipe(catchError(() => of([]))),
    }).subscribe({
      next: ({ barbers, services }) => {
        this.barbers.set(
          [...barbers].sort((a, b) =>
            `${a.firstName} ${a.lastName}`.localeCompare(`${b.firstName} ${b.lastName}`),
          ),
        );
        this.services.set(services);
        this.loading.set(false);
      },
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }

  bookParams(barber: ActiveBarber): Record<string, string> | null {
    return this.bookLink() === '/customer/book' ? { barberId: barber.barberId } : null;
  }

  tags(barber: ActiveBarber): string[] {
    const names = this.serviceNames();
    return barber.serviceIds
      .map((id) => names.get(id))
      .filter((name): name is string => !!name)
      .slice(0, MAX_TAGS);
  }
}
