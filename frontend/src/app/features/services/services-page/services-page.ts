import { formatNumber } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import {
  Component,
  DestroyRef,
  ElementRef,
  OnInit,
  afterNextRender,
  afterRenderEffect,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { AuthorizationService } from '../../../core/auth/authorization.service';
import { TaxRates, TaxRatesService } from '../../../core/billing/tax-rates.service';
import {
  BarberService,
  SERVICE_CATEGORIES,
  ServiceCategory,
} from '../../../core/catalog/catalog.models';
import { CatalogService } from '../../../core/catalog/catalog.service';
import { AppError, toAppError } from '../../../core/errors/app-error';
import { LanguageService } from '../../../core/i18n/language.service';
import { EmptyState } from '../../../shared/components/empty-state/empty-state';
import { ErrorBanner } from '../../../shared/components/error-banner/error-banner';
import { LoadingState } from '../../../shared/components/loading-state/loading-state';
import { LocalCurrencyPipe } from '../../../shared/pipes/local-currency.pipe';
import { ServiceIcon } from '../service-icon/service-icon';

export type ServiceTab = 'ALL' | ServiceCategory;

interface TabView {
  id: ServiceTab;
  label: string;
  count: number;
}

/** Ignores case and accents, so "coupe" finds "Coupé". */
function normalize(text: string): string {
  return text.normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase().trim();
}

@Component({
  imports: [
    RouterLink,
    TranslatePipe,
    LocalCurrencyPipe,
    EmptyState,
    ErrorBanner,
    LoadingState,
    ServiceIcon,
  ],
  selector: 'app-services-page',
  styleUrl: './services-page.css',
  templateUrl: './services-page.html',
})
export class ServicesPage implements OnInit {
  private catalog = inject(CatalogService);
  private taxRatesService = inject(TaxRatesService);
  private language = inject(LanguageService);
  private authorization = inject(AuthorizationService);
  private destroyRef = inject(DestroyRef);

  private readonly tabList = viewChild<ElementRef<HTMLElement>>('tabList');
  readonly canScrollLeft = signal(false);
  readonly canScrollRight = signal(false);

  /** Visitors see Book (it leads to log in); signed-in staff cannot book, like the header's "Book now". */
  readonly canBook = computed(() => {
    const state = this.authorization.state();
    return !state.authenticated || this.authorization.allows('/book');
  });

  readonly services = signal<BarberService[]>([]);
  readonly loading = signal(true);
  readonly error = signal<AppError | null>(null);
  readonly taxRates = signal<TaxRates | null>(null);
  readonly activeTab = signal<ServiceTab>('ALL');
  readonly query = signal('');

  private readonly countByCategory = computed(() => {
    const counts = new Map<ServiceCategory, number>();
    for (const service of this.services()) {
      counts.set(service.category, (counts.get(service.category) ?? 0) + 1);
    }
    return counts;
  });

  /** Every category gets a tab, so an empty one can say "coming soon". */
  readonly tabs = computed<TabView[]>(() => [
    { id: 'ALL', label: 'services.tabs.all', count: this.services().length },
    ...SERVICE_CATEGORIES.map((category) => ({
      id: category,
      label: `services.tabs.categories.${category}`,
      count: this.countByCategory().get(category) ?? 0,
    })),
  ]);

  readonly inActiveTab = computed(() => {
    const tab = this.activeTab();
    return tab === 'ALL' ? this.services() : this.services().filter((s) => s.category === tab);
  });

  readonly visibleServices = computed(() => {
    const query = normalize(this.query());
    if (!query) return this.inActiveTab();
    return this.inActiveTab().filter((s) =>
      normalize(`${s.name} ${s.description}`).includes(query),
    );
  });

  readonly activeCategoryLabel = computed(() => {
    const tab = this.activeTab();
    return tab === 'ALL' ? null : `services.tabs.categories.${tab}`;
  });

  readonly taxNote = computed(() => {
    const rates = this.taxRates();
    if (!rates) return null;
    const locale = this.language.locale();
    return {
      gst: formatNumber(rates.gstRate, locale, '1.0-3'),
      qst: formatNumber(rates.qstRate, locale, '1.0-3'),
    };
  });

  constructor() {
    // Show the arrows only when some tabs are hidden, and keep them right when the size changes.
    afterRenderEffect(() => {
      this.tabs();
      this.updateTabScroll();
    });
    afterNextRender(() => {
      const list = this.tabList()?.nativeElement;
      if (!list || typeof ResizeObserver === 'undefined') return;
      const observer = new ResizeObserver(() => this.updateTabScroll());
      observer.observe(list);
      this.destroyRef.onDestroy(() => observer.disconnect());
    });
  }

  ngOnInit(): void {
    this.load();
    // The tax note is optional: without the rates the page still says "before tax".
    this.taxRatesService.getTaxRates().subscribe({
      next: (rates) => this.taxRates.set(rates),
      error: () => this.taxRates.set(null),
    });
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.catalog.getActiveServices().subscribe({
      next: (services) => {
        this.services.set(this.sortForDisplay(services));
        this.loading.set(false);
      },
      error: (error: unknown) => {
        this.error.set(
          error instanceof HttpErrorResponse
            ? toAppError(error)
            : toAppError(new HttpErrorResponse({ status: 0 })),
        );
        this.loading.set(false);
      },
    });
  }

  selectTab(tab: ServiceTab): void {
    this.activeTab.set(tab);
    this.tabList()
      ?.nativeElement.querySelector<HTMLElement>(`#tab-${tab}`)
      ?.scrollIntoView({ block: 'nearest', inline: 'nearest', behavior: 'smooth' });
  }

  /** The arrow buttons move the tab row by most of its width. */
  scrollTabs(direction: -1 | 1): void {
    const list = this.tabList()?.nativeElement;
    list?.scrollBy({ left: direction * list.clientWidth * 0.7, behavior: 'smooth' });
  }

  /** A mouse wheel over the tab row scrolls it sideways, until it reaches an end. */
  onTabWheel(event: WheelEvent): void {
    const list = this.tabList()?.nativeElement;
    if (!list || Math.abs(event.deltaY) <= Math.abs(event.deltaX)) return;
    const canMove = event.deltaY < 0 ? this.canScrollLeft() : this.canScrollRight();
    if (!canMove) return;
    event.preventDefault();
    list.scrollLeft += event.deltaY;
  }

  updateTabScroll(): void {
    const list = this.tabList()?.nativeElement;
    if (!list) return;
    this.canScrollLeft.set(list.scrollLeft > 1);
    this.canScrollRight.set(list.scrollLeft + list.clientWidth < list.scrollWidth - 1);
  }

  /** Arrow keys, Home and End move between tabs (WAI-ARIA tabs pattern). */
  onTabKeydown(event: KeyboardEvent, index: number): void {
    const tabs = this.tabs();
    const next: Record<string, number> = {
      ArrowRight: (index + 1) % tabs.length,
      ArrowLeft: (index - 1 + tabs.length) % tabs.length,
      Home: 0,
      End: tabs.length - 1,
    };
    if (!(event.key in next)) return;
    event.preventDefault();
    const target = tabs[next[event.key]];
    this.selectTab(target.id);
    this.tabList()?.nativeElement.querySelector<HTMLElement>(`#tab-${target.id}`)?.focus();
  }

  onSearch(event: Event): void {
    this.query.set((event.target as HTMLInputElement).value);
  }

  clearSearch(): void {
    this.query.set('');
  }

  /** Whole dollars show as "$35"; cents stay, e.g. "$22.50". */
  priceDigits(price: number): string {
    return Number.isInteger(price) ? '1.0-0' : '1.2-2';
  }

  /** Same order as the tabs, then by name. */
  private sortForDisplay(services: BarberService[]): BarberService[] {
    const order = (category: ServiceCategory) => SERVICE_CATEGORIES.indexOf(category);
    return [...services].sort(
      (a, b) => order(a.category) - order(b.category) || a.name.localeCompare(b.name),
    );
  }
}
