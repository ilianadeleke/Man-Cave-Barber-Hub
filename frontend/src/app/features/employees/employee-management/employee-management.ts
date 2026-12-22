import {
  Component,
  ElementRef,
  Injector,
  OnInit,
  afterNextRender,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';

import { EmployeeForm } from '../employee-form/employee-form';
import { BarberAvatar } from '../../../shared/components/barber-avatar/barber-avatar';
import { EmployeeApiClient } from '../services/employee-api-client';
import { BarberResponseDTO } from '../models/barber-response.dto';

import { TranslatePipe } from '@ngx-translate/core';
import { Card } from '../../../shared/components/card/card';
import { EmptyState } from '../../../shared/components/empty-state/empty-state';
import { LoadingState } from '../../../shared/components/loading-state/loading-state';
import { SectionHeading } from '../../../shared/components/section-heading/section-heading';

@Component({
  selector: 'app-employee-management',
  imports: [
    EmployeeForm,
    BarberAvatar,
    TranslatePipe,
    Card,
    EmptyState,
    LoadingState,
    SectionHeading,
  ],
  templateUrl: './employee-management.html',
  styleUrls: ['../../admin/admin-table.css', '../../admin/admin.css', './employee-management.css'],
})
export class EmployeeManagement implements OnInit {
  private readonly api = inject(EmployeeApiClient);
  private readonly injector = inject(Injector);
  private readonly editForm = viewChild<EmployeeForm>('editForm');
  private previewVersion = 0;

  readonly editing = signal<BarberResponseDTO | null>(null);
  readonly removing = signal<BarberResponseDTO | null>(null);
  readonly updateNotice = signal<string | null>(null);
  readonly photoWarning = signal(false);
  readonly upcoming = signal<number | null>(null);
  readonly previewLoading = signal(false);
  readonly deactivateError = signal(false);
  readonly deactivating = signal(false);

  private readonly addDialog = viewChild<ElementRef<HTMLDialogElement>>('addDialog');
  private readonly employeeForm = viewChild<EmployeeForm>('addForm');
  private readonly addButton = viewChild<ElementRef<HTMLButtonElement>>('addButton');

  readonly employees = signal<BarberResponseDTO[]>([]);
  readonly activeCount = computed(
    () => this.employees().filter((employee) => employee.barberStatus === 'ACTIVE').length,
  );
  readonly showForm = signal(false);
  readonly loading = signal(false);
  readonly error = signal(false);
  readonly success = signal(false);
  readonly invitationRequested = signal(false);

  ngOnInit(): void {
    this.loadEmployees();
  }

  loadEmployees(): void {
    this.loading.set(true);
    this.error.set(false);

    this.api.getBarbers().subscribe({
      next: (employees) => {
        this.employees.set(employees);
        this.loading.set(false);
      },

      error: () => {
        this.error.set(true);
        this.loading.set(false);
      },
    });
  }

  openForm(): void {
    this.clearNotices();
    this.showForm.set(true);
    afterNextRender(
      () => {
        const dialog = this.addDialog()?.nativeElement;
        if (this.showForm() && dialog && !dialog.open) dialog.showModal();
      },
      { injector: this.injector },
    );
  }

  closeForm(event?: Event): void {
    event?.preventDefault();
    if (this.employeeForm()?.submitting()) return;
    this.addDialog()?.nativeElement.close();
    this.showForm.set(false);
    afterNextRender(() => this.addButton()?.nativeElement.focus(), { injector: this.injector });
  }

  openEdit(employee: BarberResponseDTO, dialog: HTMLDialogElement): void {
    this.clearNotices();
    this.editing.set(employee);
    afterNextRender(() => dialog.showModal(), { injector: this.injector });
  }

  closeEdit(dialog: HTMLDialogElement, event?: Event): void {
    event?.preventDefault();
    if (this.editForm()?.submitting()) return;
    dialog.close();
    this.editing.set(null);
  }

  onEmployeeUpdated(employee: BarberResponseDTO, dialog: HTMLDialogElement): void {
    this.replaceEmployee(employee);
    this.closeEdit(dialog);
    this.updateNotice.set('employees.updated');
  }

  openDeactivate(employee: BarberResponseDTO, dialog: HTMLDialogElement): void {
    this.clearNotices();
    this.removing.set(employee);
    this.deactivateError.set(false);
    this.previewDeactivation();
    afterNextRender(() => dialog.showModal(), { injector: this.injector });
  }

  previewDeactivation(): void {
    const employee = this.removing();
    if (!employee) return;
    const version = ++this.previewVersion;
    this.upcoming.set(null);
    this.previewLoading.set(true);
    this.deactivateError.set(false);
    this.api.previewDeactivation(employee.barberId).subscribe({
      next: (preview) => {
        if (version !== this.previewVersion) return;
        this.upcoming.set(preview.upcomingAppointments);
        this.previewLoading.set(false);
      },
      error: () => {
        if (version !== this.previewVersion) return;
        this.previewLoading.set(false);
        this.deactivateError.set(true);
      },
    });
  }

  closeDeactivate(dialog: HTMLDialogElement, event?: Event): void {
    event?.preventDefault();
    if (this.deactivating()) return;
    this.previewVersion++;
    dialog.close();
    this.removing.set(null);
  }

  confirmDeactivate(dialog: HTMLDialogElement): void {
    const employee = this.removing();
    const count = this.upcoming();
    if (!employee || count === null || this.deactivating()) return;
    this.deactivating.set(true);
    this.deactivateError.set(false);
    this.api.deactivateBarber(employee.barberId, count > 0).subscribe({
      next: (updated) => {
        this.deactivating.set(false);
        this.replaceEmployee(updated);
        this.closeDeactivate(dialog);
        this.updateNotice.set('employees.deactivated');
      },
      error: (response) => {
        this.deactivating.set(false);
        if (response.status === 409) {
          this.previewDeactivation();
        } else {
          this.deactivateError.set(true);
        }
      },
    });
  }

  private replaceEmployee(employee: BarberResponseDTO): void {
    this.employees.update((employees) =>
      employees.map((item) => (item.barberId === employee.barberId ? employee : item)),
    );
  }

  private clearNotices(): void {
    this.success.set(false);
    this.updateNotice.set(null);
    this.photoWarning.set(false);
  }

  onEmployeeAdded(employee: BarberResponseDTO): void {
    this.closeForm();
    this.success.set(true);
    this.invitationRequested.set(employee.invitationRequested === true);

    this.loadEmployees();
  }
}
