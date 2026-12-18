import {
  Component,
  EventEmitter,
  OnInit,
  Output,
  inject,
  input,
  signal,
  viewChild,
} from '@angular/core';

import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  FormBuilder,
  FormControl,
  FormGroup,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';

import { EmployeeApiClient, CatalogServiceOption } from '../services/employee-api-client';
import { BarberResponseDTO } from '../models/barber-response.dto';
import { EmployeeFormDTO } from '../models/employee-form.dto';

import { TranslatePipe } from '@ngx-translate/core';

import { applyApiFieldErrors, fieldError, readApiError } from '../../../core/auth/form-errors';
import { AppValidators } from '../../../core/validation/app-validators';
import { FormInput } from '../../../shared/components/form-input/form-input';
import { maxDecimals } from '../../admin/settings/billing/billing-settings.models';

import { ImagePicker } from '../../../shared/components/image-picker/image-picker';

@Component({
  selector: 'app-employee-form',
  imports: [ReactiveFormsModule, TranslatePipe, FormInput, ImagePicker],
  templateUrl: './employee-form.html',
  styleUrl: './employee-form.css',
})
export class EmployeeForm implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(EmployeeApiClient);

  readonly employee = input<BarberResponseDTO | null>(null);
  readonly photoPicker = viewChild(ImagePicker);

  @Output() employeeUpdated = new EventEmitter<BarberResponseDTO>();

  @Output() employeeAdded = new EventEmitter<BarberResponseDTO>();

  @Output() cancelled = new EventEmitter<void>();

  @Output() photoSaveFailed = new EventEmitter<void>();

  readonly submitting = signal(false);
  readonly needsReview = signal(false);
  readonly error = signal('');

  readonly services = signal<CatalogServiceOption[]>([]);
  readonly catalogError = signal(false);
  readonly catalogLoading = signal(true);

  ngOnInit(): void {
    const employee = this.employee();
    if (employee) {
      this.form.patchValue({
        firstName: employee.firstName,
        lastName: employee.lastName,
        email: employee.email,
        phoneNumber: employee.phoneNumber,
        barberPercentage: employee.barberPercentage,
        bio: employee.bio ?? '',
        serviceIds: [...employee.serviceIds],
      });
    }
    this.api.getServices().subscribe({
      next: (services) => {
        const selected = employee?.serviceIds ?? [];
        const options = services.filter((s) => s.active || selected.includes(s.serviceId));
        for (const id of selected) {
          if (!options.some((service) => service.serviceId === id)) {
            options.push({ serviceId: id, name: id, active: false });
          }
        }
        this.services.set(options);
        this.catalogLoading.set(false);
      },
      error: () => {
        this.catalogError.set(true);
        this.catalogLoading.set(false);
      },
    });
  }

  readonly form: FormGroup<{
    firstName: FormControl<string>;
    lastName: FormControl<string>;
    email: FormControl<string>;
    phoneNumber: FormControl<string>;
    barberPercentage: FormControl<number | null>;
    bio: FormControl<string>;
    serviceIds: FormControl<string[]>;
  }> = this.fb.nonNullable.group({
    firstName: ['', [AppValidators.notBlank, Validators.maxLength(100)]],

    lastName: ['', [AppValidators.notBlank, Validators.maxLength(100)]],

    email: ['', [AppValidators.notBlank, AppValidators.email, Validators.maxLength(254)]],

    phoneNumber: ['', [AppValidators.notBlank, AppValidators.phone]],

    barberPercentage: this.fb.control<number | null>(60, [
      Validators.required,
      Validators.min(0),
      Validators.max(100),
      maxDecimals(2),
    ]),

    bio: ['', Validators.maxLength(2000)],

    serviceIds: this.fb.nonNullable.control<string[]>([], AppValidators.notBlank),
  });

  /** Shown read-only: always what is left after the barber's share. */
  readonly shopShare = new FormControl<number | null>(40);

  constructor() {
    this.form.controls.barberPercentage.valueChanges
      .pipe(takeUntilDestroyed())
      .subscribe((share) => this.shopShare.setValue(share === null ? null : this.shopPercentage));
  }

  get servicesError() {
    return fieldError(this.form.controls.serviceIds);
  }

  get hasUnavailableServices(): boolean {
    return this.services().some(
      (service) =>
        !service.active && this.form.controls.serviceIds.value.includes(service.serviceId),
    );
  }

  get shopPercentage(): number {
    const barberPercentage = this.form.controls.barberPercentage.value ?? 0;

    return Math.round((100 - barberPercentage) * 100) / 100;
  }

  toggleService(id: string, event: Event): void {
    const checkbox = event.target as HTMLInputElement;

    const selected = this.form.controls.serviceIds.value;
    this.form.controls.serviceIds.setValue(
      checkbox.checked ? [...new Set([...selected, id])] : selected.filter((x) => x !== id),
    );

    this.form.controls.serviceIds.markAsTouched();
  }

  submit(): void {
    this.error.set('');

    if (
      this.form.invalid ||
      this.photoPicker()?.invalid() ||
      this.submitting() ||
      this.needsReview() ||
      this.catalogLoading() ||
      this.catalogError() ||
      this.hasUnavailableServices
    ) {
      this.form.markAllAsTouched();
      return;
    }

    const values = this.form.getRawValue();
    if (values.barberPercentage === null) return;

    const request: EmployeeFormDTO = {
      firstName: values.firstName.trim(),
      lastName: values.lastName.trim(),
      email: values.email.trim().toLowerCase(),
      phoneNumber: values.phoneNumber.trim(),
      role: 'BARBER',
      barberPercentage: values.barberPercentage,
      shopPercentage: this.shopPercentage,
      barberStatus: this.employee()?.barberStatus ?? 'ACTIVE',
      bio: values.bio.trim() || null,
      profilePhotoUrl: null, // Photo mutations are handled only by the photo endpoint.
      serviceIds: values.serviceIds,
    };

    const photo = this.photoPicker()?.selection();
    this.submitting.set(true);

    const employee = this.employee();
    const save = employee
      ? this.api.updateBarber(employee.barberId, request)
      : this.api.addBarber(request);
    save.subscribe({
      next: (saved) => this.savePhoto(saved, photo),

      error: (response) => {
        this.submitting.set(false);
        const placed = applyApiFieldErrors(this.form, readApiError(response), {});

        if (placed) {
          return;
        }

        if (response.status === 409) {
          this.error.set('duplicate');
        } else if (response.status === 422) {
          this.error.set('required');
        } else if (!this.employee() && (response.status === 0 || response.status >= 500)) {
          this.needsReview.set(true);
          this.error.set('review');
        } else {
          this.error.set('error');
        }
      },
    });
  }

  private savePhoto(saved: BarberResponseDTO, photo: File | null | undefined): void {
    if (photo === undefined) {
      this.finishSave(saved);
      return;
    }

    const change = photo
      ? this.api.uploadPhoto(saved.barberId, photo)
      : this.api.removePhoto(saved.barberId);
    change.subscribe({
      next: (updated) =>
        this.finishSave({ ...updated, invitationRequested: saved.invitationRequested }),
      error: () => {
        // The profile was already saved. Never repeat account provisioning after a photo error.
        this.photoSaveFailed.emit();
        this.finishSave(saved);
      },
    });
  }

  private finishSave(saved: BarberResponseDTO): void {
    this.submitting.set(false);
    if (this.employee()) {
      this.employeeUpdated.emit(saved);
    } else {
      this.employeeAdded.emit(saved);
    }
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
