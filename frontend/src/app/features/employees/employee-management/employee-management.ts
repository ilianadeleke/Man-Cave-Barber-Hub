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
import { EmployeeApiClient } from '../services/employee-api-client';
import { BarberResponseDTO } from '../models/barber-response.dto';

import { TranslatePipe } from '@ngx-translate/core';
import { Card } from '../../../shared/components/card/card';
import { EmptyState } from '../../../shared/components/empty-state/empty-state';
import { LoadingState } from '../../../shared/components/loading-state/loading-state';
import { SectionHeading } from '../../../shared/components/section-heading/section-heading';

@Component({
  selector: 'app-employee-management',
  imports: [EmployeeForm, TranslatePipe, Card, EmptyState, LoadingState, SectionHeading],
  templateUrl: './employee-management.html',
  styleUrls: ['../../admin/admin-table.css', './employee-management.css'],
})
export class EmployeeManagement implements OnInit {
  private readonly api = inject(EmployeeApiClient);

  private readonly injector = inject(Injector);
  private readonly addDialog = viewChild<ElementRef<HTMLDialogElement>>('addDialog');
  private readonly employeeForm = viewChild(EmployeeForm);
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
    this.success.set(false);
    this.showForm.set(true);
    afterNextRender(
      () => {
        const dialog = this.addDialog()?.nativeElement;
        if (dialog && !dialog.open) dialog.showModal();
      },
      { injector: this.injector },
    );
  }

  closeForm(event?: Event): void {
    event?.preventDefault();
    if (event && this.employeeForm()?.submitting()) return;
    this.addDialog()?.nativeElement.close();
    this.showForm.set(false);
    afterNextRender(() => this.addButton()?.nativeElement.focus(), { injector: this.injector });
  }

  onEmployeeAdded(employee: BarberResponseDTO): void {
    this.closeForm();
    this.success.set(true);
    this.invitationRequested.set(employee.invitationRequested === true);

    this.loadEmployees();
  }
}
