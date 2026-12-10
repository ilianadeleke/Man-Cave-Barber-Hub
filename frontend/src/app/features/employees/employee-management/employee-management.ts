import { Component, OnInit, inject, signal } from '@angular/core';

import { EmployeeForm } from '../employee-form/employee-form';
import { EmployeeApiClient } from '../services/employee-api-client';
import { BarberResponseDTO } from '../models/barber-response.dto';

import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-employee-management',
  imports: [EmployeeForm, TranslatePipe],
  templateUrl: './employee-management.html',
  styleUrl: './employee-management.css',
})
export class EmployeeManagement implements OnInit {
  private readonly api = inject(EmployeeApiClient);

  readonly employees = signal<BarberResponseDTO[]>([]);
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
  }

  closeForm(): void {
    this.showForm.set(false);
  }

  onEmployeeAdded(employee: BarberResponseDTO): void {
    this.showForm.set(false);
    this.success.set(true);
    this.invitationRequested.set(employee.invitationRequested === true);

    this.loadEmployees();
  }

}
