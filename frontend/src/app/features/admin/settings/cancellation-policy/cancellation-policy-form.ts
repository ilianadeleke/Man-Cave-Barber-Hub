import { Component, OnInit, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { finalize } from 'rxjs';
import {
  applyApiFieldErrors,
  generalErrorKey,
  readApiError,
} from '../../../../core/auth/form-errors';
import { wholeNumber } from '../../../../core/catalog/catalog.models';
import { FormInput } from '../../../../shared/components/form-input/form-input';
import {
  CancellationPolicyService,
  NOTICE_HOURS_MAX,
  NOTICE_HOURS_MIN,
} from './cancellation-policy.service';

/** Settings > Cancellations: the deadline customers see on My account (CUST-06). */
@Component({
  selector: 'app-cancellation-policy-form',
  imports: [ReactiveFormsModule, TranslatePipe, FormInput],
  templateUrl: './cancellation-policy-form.html',
  styleUrl: './cancellation-policy-form.css',
})
export class CancellationPolicyForm implements OnInit {
  private readonly fb = inject(NonNullableFormBuilder);
  private readonly api = inject(CancellationPolicyService);

  readonly min = NOTICE_HOURS_MIN;
  readonly max = NOTICE_HOURS_MAX;

  readonly form = this.fb.group({
    noticeHours: this.fb.control<number | null>(null, [
      Validators.required,
      wholeNumber,
      Validators.min(NOTICE_HOURS_MIN),
      Validators.max(NOTICE_HOURS_MAX),
    ]),
  });

  readonly loading = signal(true);
  readonly loadError = signal(false);
  readonly saving = signal(false);
  readonly saved = signal(false);
  readonly formError = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.loadError.set(false);
    this.api
      .get()
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (policy) => this.form.setValue({ noticeHours: policy.noticeHours }),
        error: () => this.loadError.set(true),
      });
  }

  save(): void {
    this.saved.set(false);
    this.formError.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.saving.set(true);
    this.api
      .save(Number(this.form.getRawValue().noticeHours))
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: (policy) => {
          this.form.setValue({ noticeHours: policy.noticeHours });
          this.form.markAsPristine();
          this.saved.set(true);
        },
        error: (error: unknown) => {
          const apiError = readApiError(error);
          if (!applyApiFieldErrors(this.form, apiError, {})) {
            this.formError.set(generalErrorKey(apiError));
          }
        },
      });
  }
}
