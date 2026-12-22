import {
  Component,
  ElementRef,
  Injector,
  afterNextRender,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { finalize } from 'rxjs';
import { generalErrorKey, readApiError } from '../../../core/auth/form-errors';
import { BarberService, CATEGORY_LABELS } from '../../../core/catalog/catalog.models';
import { CatalogService } from '../../../core/catalog/catalog.service';
import { LocalCurrencyPipe } from '../../../shared/pipes/local-currency.pipe';
import { ServiceFormDialog } from '../service-form-dialog/service-form-dialog';
import { SectionHeading } from '../../../shared/components/section-heading/section-heading';
import { Card } from '../../../shared/components/card/card';
import { EmptyState } from '../../../shared/components/empty-state/empty-state';
import { LoadingState } from '../../../shared/components/loading-state/loading-state';
import { DialogFocus } from '../../../shared/directives/dialog-focus';

interface FormDialogState {
  service: BarberService | null;
}

@Component({
  imports: [
    DialogFocus,
    TranslatePipe,
    LocalCurrencyPipe,
    ServiceFormDialog,
    SectionHeading,
    Card,
    EmptyState,
    LoadingState,
  ],
  selector: 'app-manage-services-page',
  styleUrls: ['../admin.css', '../admin-table.css', './manage-services-page.css'],
  templateUrl: './manage-services-page.html',
})
export class ManageServicesPage {
  private catalog = inject(CatalogService);
  private injector = inject(Injector);

  readonly categoryLabels = CATEGORY_LABELS;

  readonly services = signal<BarberService[]>([]);
  readonly search = signal('');
  readonly statusFilter = signal<'all' | 'active' | 'hidden'>('all');
  readonly activeCount = computed(() => this.services().filter((service) => service.active).length);
  readonly visibleServices = computed(() => {
    const query = this.search().trim().toLocaleLowerCase();
    const status = this.statusFilter();
    return this.services().filter((service) => {
      const matchesStatus = status === 'all' || service.active === (status === 'active');
      return (
        matchesStatus &&
        `${service.name} ${service.description}`.toLocaleLowerCase().includes(query)
      );
    });
  });
  readonly loading = signal(true);
  readonly loadError = signal<string | null>(null);

  readonly formDialog = signal<FormDialogState | null>(null);

  readonly toDeactivate = signal<BarberService | null>(null);
  readonly deactivating = signal(false);
  readonly deactivateError = signal<string | null>(null);

  private readonly cancelDeactivateButton =
    viewChild<ElementRef<HTMLButtonElement>>('cancelDeactivateButton');

  constructor() {
    this.catalog
      .getAllServices()
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (services) => this.services.set(sortByName(services)),
        error: (error: unknown) => this.loadError.set(generalErrorKey(readApiError(error))),
      });
  }

  openAdd(): void {
    this.formDialog.set({ service: null });
  }

  openEdit(service: BarberService): void {
    this.formDialog.set({ service });
  }

  closeForm(): void {
    this.formDialog.set(null);
  }

  onSaved(saved: BarberService): void {
    this.services.update((services) =>
      sortByName([...services.filter((s) => s.serviceId !== saved.serviceId), saved]),
    );
    this.closeForm();
  }

  askDeactivate(service: BarberService): void {
    this.deactivateError.set(null);
    this.toDeactivate.set(service);
    afterNextRender(() => this.cancelDeactivateButton()?.nativeElement.focus(), {
      injector: this.injector,
    });
  }

  cancelDeactivate(): void {
    this.toDeactivate.set(null);
  }

  confirmDeactivate(): void {
    const service = this.toDeactivate();
    if (!service) return;

    this.deactivating.set(true);
    this.deactivateError.set(null);
    this.catalog
      .deactivateService(service.serviceId)
      .pipe(finalize(() => this.deactivating.set(false)))
      .subscribe({
        next: () => {
          this.services.update((services) =>
            services.map((s) => (s.serviceId === service.serviceId ? { ...s, active: false } : s)),
          );
          this.toDeactivate.set(null);
        },
        error: (error: unknown) => this.deactivateError.set(generalErrorKey(readApiError(error))),
      });
  }
}

function sortByName(services: BarberService[]): BarberService[] {
  return [...services].sort((a, b) => a.name.localeCompare(b.name));
}
