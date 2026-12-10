import { Component, EventEmitter, OnInit, Output, inject, signal } from '@angular/core';

import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { EmployeeApiClient, CatalogServiceOption } from '../services/employee-api-client';
import { BarberResponseDTO } from '../models/barber-response.dto';
import { EmployeeFormDTO } from '../models/employee-form.dto';

import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-employee-form',
  imports: [ReactiveFormsModule, TranslatePipe],
  templateUrl: './employee-form.html',
  styleUrl: './employee-form.css',
})
export class EmployeeForm implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(EmployeeApiClient);

  @Output() employeeAdded = new EventEmitter<BarberResponseDTO>();

  @Output() cancelled = new EventEmitter<void>();

  readonly submitting = signal(false);
  readonly needsReview = signal(false);
  readonly error = signal('');

  readonly services = signal<CatalogServiceOption[]>([]);
  readonly catalogError = signal(false);
  readonly catalogLoading = signal(true);

  ngOnInit(): void {
    this.api.getServices().subscribe({
      next: (services) => { this.services.set(services.filter(s => s.active)); this.catalogLoading.set(false); },
      error: () => { this.catalogError.set(true); this.catalogLoading.set(false); },
    });
  }

  readonly form = this.fb.nonNullable.group({
    firstName: ['', [Validators.required, Validators.maxLength(100)]],

    lastName: ['', [Validators.required, Validators.maxLength(100)]],

    email: ['', [Validators.required, Validators.email, Validators.maxLength(255)]],

    phoneNumber: ['', [Validators.required, Validators.maxLength(30)]],

    barberPercentage: [60, [Validators.required, Validators.min(0), Validators.max(100)]],

    bio: ['', Validators.maxLength(2000)],

    profilePhotoUrl: ['', Validators.maxLength(2048)],

    serviceIds: this.fb.nonNullable.control<string[]>([], Validators.required),
  });

  get shopPercentage(): number {
    const barberPercentage = this.form.controls.barberPercentage.value;

    return Math.round((100 - barberPercentage) * 100) / 100;
  }

  toggleService(id: string, event: Event): void {
    const checkbox = event.target as HTMLInputElement;

    const selected = this.form.controls.serviceIds.value;
    this.form.controls.serviceIds.setValue(checkbox.checked ? [...new Set([...selected, id])] : selected.filter(x => x !== id));

    this.form.controls.serviceIds.markAsTouched();
  }

  submit(): void {
    this.error.set('');

    if (this.form.invalid || this.submitting() || this.needsReview()) {
      this.form.markAllAsTouched();
      return;
    }

    const values = this.form.getRawValue();

    if (!values.firstName.trim() || !values.lastName.trim() || !values.phoneNumber.trim()) {
      this.error.set('required');
      return;
    }

    const request: EmployeeFormDTO = {
      firstName: values.firstName.trim(),
      lastName: values.lastName.trim(),
      email: values.email.trim().toLowerCase(),
      phoneNumber: values.phoneNumber.trim(),
      role: 'BARBER',
      barberPercentage: values.barberPercentage,
      shopPercentage: this.shopPercentage,
      barberStatus: 'ACTIVE',
      bio: values.bio.trim() || null,
      profilePhotoUrl: values.profilePhotoUrl.trim() || null,
      serviceIds: values.serviceIds,
    };

    this.submitting.set(true);

    this.api.addBarber(request).subscribe({
      next: (employee) => {
        this.submitting.set(false);
        this.employeeAdded.emit(employee);
      },

      error: (response) => {
        this.submitting.set(false);

        if (response.status === 409) {
          this.error.set('duplicate');
        } else if (response.status === 422) {
          this.error.set('required');
        } else if (response.status === 0 || response.status >= 500) {
          this.needsReview.set(true);
          this.error.set('review');
        } else {
          this.error.set('error');
        }
      },
    });
  }

  getErrorMessage(): string {
    switch (this.error()) {
      case 'duplicate':
        return 'employees.duplicate';
      case 'required':
        return 'employees.required';
      case 'review':
        return 'employees.reviewRequired';
      case 'error':
        return 'employees.error';
      default:
        return '';
    }
  }
}
