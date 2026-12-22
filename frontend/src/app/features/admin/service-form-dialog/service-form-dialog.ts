import {
  Component,
  ElementRef,
  OnInit,
  afterNextRender,
  computed,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { finalize } from 'rxjs';
import {
  applyApiFieldErrors,
  fieldError,
  generalErrorKey,
  readApiError,
} from '../../../core/auth/form-errors';
import {
  BarberService,
  CATEGORY_LABELS,
  SERVICE_BADGE_MAX_LENGTH,
  SERVICE_CATEGORIES,
  SERVICE_DESCRIPTION_MAX_LENGTH,
  SERVICE_NAME_MAX_LENGTH,
  ServiceCategory,
  ServiceRequest,
  positive,
  wholeNumber,
} from '../../../core/catalog/catalog.models';
import { CatalogService } from '../../../core/catalog/catalog.service';
import { AppValidators } from '../../../core/validation/app-validators';
import { FormInput } from '../../../shared/components/form-input/form-input';
import { DialogFocus } from '../../../shared/directives/dialog-focus';

@Component({
  imports: [ReactiveFormsModule, TranslatePipe, FormInput, DialogFocus],
  selector: 'app-service-form-dialog',
  styleUrls: ['../admin.css', './service-form-dialog.css'],
  templateUrl: './service-form-dialog.html',
})
export class ServiceFormDialog implements OnInit {
  private fb = inject(NonNullableFormBuilder);
  private catalog = inject(CatalogService);

  readonly service = input<BarberService | null>(null);
  readonly saved = output<BarberService>();
  readonly cancelled = output<void>();

  readonly categories = SERVICE_CATEGORIES;
  readonly categoryLabels = CATEGORY_LABELS;

  readonly form = this.fb.group({
    name: ['', [AppValidators.notBlank, Validators.maxLength(SERVICE_NAME_MAX_LENGTH)]],
    description: [
      '',
      [AppValidators.notBlank, Validators.maxLength(SERVICE_DESCRIPTION_MAX_LENGTH)],
    ],
    category: ['' as ServiceCategory | '', Validators.required],
    price: [null as number | null, [Validators.required, AppValidators.price]],
    durationMinutes: [null as number | null, [Validators.required, positive, wholeNumber]],
    active: [true],
    badge: ['', Validators.maxLength(SERVICE_BADGE_MAX_LENGTH)],
    priceFrom: [false],
  });

  readonly submitting = signal(false);
  readonly formError = signal<string | null>(null);

  private readonly nameInput = viewChild('nameInput', { read: ElementRef<HTMLElement> });
  private readonly formState = toSignal(this.form.events);

  // Only the category <select> needs this: app-form-input shows its own errors.
  readonly categoryError = computed(() => {
    this.formState();
    return fieldError(this.form.controls.category);
  });

  constructor() {
    afterNextRender(() => this.nameInput()?.nativeElement.querySelector('input')?.focus());
  }

  ngOnInit(): void {
    const service = this.service();
    if (service) {
      this.form.setValue({
        name: service.name,
        description: service.description,
        category: service.category,
        price: service.price,
        durationMinutes: service.durationMinutes,
        active: service.active,
        badge: service.badge ?? '',
        priceFrom: service.priceFrom ?? false,
      });
    }
  }

  submit(): void {
    this.formError.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const existing = this.service();
    const request = this.toRequest();
    const save$ = existing
      ? this.catalog.updateService(existing.serviceId, request)
      : this.catalog.addService(request);

    this.submitting.set(true);
    save$.pipe(finalize(() => this.submitting.set(false))).subscribe({
      next: (service) => this.saved.emit(service),
      error: (error: unknown) => {
        const apiError = readApiError(error);
        if (!applyApiFieldErrors(this.form, apiError, {})) {
          this.formError.set(generalErrorKey(apiError));
        }
      },
    });
  }

  private toRequest(): ServiceRequest {
    const value = this.form.getRawValue();
    return {
      name: value.name.trim(),
      description: value.description.trim(),
      category: value.category as ServiceCategory,
      price: Number(value.price),
      durationMinutes: Number(value.durationMinutes),
      active: value.active,
      badge: value.badge.trim() || null,
      priceFrom: value.priceFrom,
    };
  }
}
