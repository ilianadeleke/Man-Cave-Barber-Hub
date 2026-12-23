import {
  Component,
  DestroyRef,
  ElementRef,
  OnInit,
  afterRenderEffect,
  computed,
  inject,
  input,
  signal,
  viewChild,
} from '@angular/core';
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

@Component({
  imports: [RouterLink, TranslatePipe, LocalCurrencyPipe, EmptyState, LoadingState, ServiceIcon],
  selector: 'app-home-services',
  styleUrls: ['../home-section.css', './home-services.css'],
  templateUrl: './home-services.html',
})
export class HomeServices implements OnInit {
  private readonly catalog = inject(CatalogService);
  private readonly destroyRef = inject(DestroyRef);
  readonly media = inject(HomeMediaService);

  readonly bookLink = input<string | null>(null);

  readonly services = signal<BarberService[]>([]);
  readonly loading = signal(true);
  readonly failed = signal(false);
  readonly ordered = computed(() => orderForHome(this.services()));

  private readonly track = viewChild<ElementRef<HTMLElement>>('track');
  readonly canScrollPrev = signal(false);
  readonly canScrollNext = signal(false);
  private resizeObserver: ResizeObserver | null = null;
  private observedTrack: HTMLElement | null = null;

  constructor() {
    afterRenderEffect(() => {
      this.ordered();
      this.observeTrack(this.track()?.nativeElement ?? null);
      this.updateArrows();
    });
    this.destroyRef.onDestroy(() => this.resizeObserver?.disconnect());
  }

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

  scroll(direction: -1 | 1): void {
    const track = this.track()?.nativeElement;
    track?.scrollBy({ left: direction * track.clientWidth, behavior: 'smooth' });
  }

  updateArrows(): void {
    const track = this.track()?.nativeElement;
    this.canScrollPrev.set(!!track && track.scrollLeft > 1);
    this.canScrollNext.set(!!track && track.scrollLeft + track.clientWidth < track.scrollWidth - 1);
  }

  bookParams(service: BarberService): Record<string, string> | null {
    return this.bookLink() === '/customer/book' ? { serviceId: service.serviceId } : null;
  }

  priceDigits(price: number): string {
    return Number.isInteger(price) ? '1.0-0' : '1.2-2';
  }

  private observeTrack(track: HTMLElement | null): void {
    if (track === this.observedTrack || typeof ResizeObserver === 'undefined') return;
    this.resizeObserver?.disconnect();
    this.observedTrack = track;
    if (!track) return;
    this.resizeObserver = new ResizeObserver(() => this.updateArrows());
    this.resizeObserver.observe(track);
  }
}
