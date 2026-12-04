import { Component, EventEmitter, Input, Output, inject, signal } from '@angular/core';

import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { EmployeeApiClient } from '../services/employee-api-client';
import { BarberResponseDTO } from '../models/barber-response.dto';
import { EmployeeFormDTO } from '../models/employee-form.dto';

import { EMPLOYEE_TRANSLATIONS, Language } from '../employee-translations';

@Component({
  selector: 'app-employee-form',
  imports: [ReactiveFormsModule],
  templateUrl: './employee-form.html',
  styleUrl: './employee-form.css',
})
export class EmployeeForm {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(EmployeeApiClient);

  @Input() language: Language = 'en';

  @Output() employeeAdded = new EventEmitter<BarberResponseDTO>();

  @Output() cancelled = new EventEmitter<void>();

  readonly submitting = signal(false);
  readonly error = signal('');

  // TEMPORARY: local development fixture.
  // Replace with the actual catalog API before merging.
  readonly localServiceId = '37b8f97a-0000-4000-8000-000000000001';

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

  get t() {
    return EMPLOYEE_TRANSLATIONS[this.language];
  }

  get shopPercentage(): number {
    const barberPercentage = this.form.controls.barberPercentage.value;

    return Math.round((100 - barberPercentage) * 100) / 100;
  }

  toggleService(event: Event): void {
    const checkbox = event.target as HTMLInputElement;

    this.form.controls.serviceIds.setValue(checkbox.checked ? [this.localServiceId] : []);

    this.form.controls.serviceIds.markAsTouched();
  }

  submit(): void {
    this.error.set('');

    if (this.form.invalid || this.submitting()) {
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
        } else {
          this.error.set('error');
        }
      },
    });
  }

  getErrorMessage(): string {
    switch (this.error()) {
      case 'duplicate':
        return this.t.duplicate;
      case 'required':
        return this.t.required;
      case 'error':
        return this.t.error;
      default:
        return '';
    }
  }
}
