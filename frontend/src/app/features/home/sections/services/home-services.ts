import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { BarberService } from '../../../../core/catalog/catalog.models';
import { CatalogService } from '../../../../core/catalog/catalog.service';
import { EmptyState } from '../../../../shared/components/empty-state/empty-state';
import { LoadingState } from '../../../../shared/components/loading-state/loading-state';
import { LocalCurrencyPipe } from '../../../../shared/pipes/local-currency.pipe';
import { ServiceIcon } from '../../../services/service-icon/service-icon';
import { HomeMediaService } from '../../home-media.service';
import { orderForHome } from '../../service-order';
import { HomeCarousel } from '../carousel/home-carousel';

@Component({
  imports: [
    RouterLink,
    TranslatePipe,
    LocalCurrencyPipe,
    EmptyState,
    LoadingState,
    ServiceIcon,
    HomeCarousel,
  ],
  selector: 'app-home-services',
  styleUrls: ['../home-section.css', './home-services.css'],
  templateUrl: './home-services.html',
})
export class HomeServices implements OnInit {
  private readonly catalog = inject(CatalogService);
  readonly media = inject(HomeMediaService);

  readonly bookLink = input<string | null>(null);

  readonly services = signal<BarberService[]>([]);
  readonly loading = signal(true);
  readonly failed = signal(false);
  readonly ordered = computed(() => orderForHome(this.services()));

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.failed.set(false);
    this.catalog.getActiveServices().subscribe({
      next: (services) => {
        this.services.set(services);
        this.loading.set(false);
      },
      error: () => {
        this.failed.set(true);
        this.loading.set(false);
      },
    });
  }

  bookParams(service: BarberService): Record<string, string> | null {
    return this.bookLink() === '/customer/book' ? { serviceId: service.serviceId } : null;
  }

  priceDigits(price: number): string {
    return Number.isInteger(price) ? '1.0-0' : '1.2-2';
  }
}
