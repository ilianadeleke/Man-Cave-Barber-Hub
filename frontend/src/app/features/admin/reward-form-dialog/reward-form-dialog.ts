import {
  Component,
  ElementRef,
  OnInit,
  afterNextRender,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { finalize } from 'rxjs';
import { applyApiFieldErrors, generalErrorKey, readApiError } from '../../../core/auth/form-errors';
import { wholeNumber } from '../../../core/catalog/catalog.models';
import {
  REWARD_DESCRIPTION_MAX_LENGTH,
  REWARD_NAME_MAX_LENGTH,
  REWARD_POINTS_COST_MAX,
  REWARD_POINTS_COST_MIN,
  Reward,
  RewardRequest,
} from '../../../core/rewards/rewards.models';
import { RewardsService } from '../../../core/rewards/rewards.service';
import { AppValidators } from '../../../core/validation/app-validators';
import { FormInput } from '../../../shared/components/form-input/form-input';
import { DialogFocus } from '../../../shared/directives/dialog-focus';

/** Add or edit a reward (REWARD-02). */
@Component({
  imports: [ReactiveFormsModule, TranslatePipe, FormInput, DialogFocus],
  selector: 'app-reward-form-dialog',
  styleUrls: ['../admin.css', '../service-form-dialog/service-form-dialog.css'],
  templateUrl: './reward-form-dialog.html',
})
export class RewardFormDialog implements OnInit {
  private fb = inject(NonNullableFormBuilder);
  private rewards = inject(RewardsService);

  readonly reward = input<Reward | null>(null);
  readonly saved = output<Reward>();
  readonly cancelled = output<void>();

  readonly pointsMin = REWARD_POINTS_COST_MIN;
  readonly pointsMax = REWARD_POINTS_COST_MAX;

  readonly form = this.fb.group({
    name: ['', [AppValidators.notBlank, Validators.maxLength(REWARD_NAME_MAX_LENGTH)]],
    description: ['', Validators.maxLength(REWARD_DESCRIPTION_MAX_LENGTH)],
    pointsCost: [
      null as number | null,
      [
        Validators.required,
        wholeNumber,
        Validators.min(REWARD_POINTS_COST_MIN),
        Validators.max(REWARD_POINTS_COST_MAX),
      ],
    ],
    active: [true],
  });

  readonly submitting = signal(false);
  readonly formError = signal<string | null>(null);

  private readonly nameInput = viewChild('nameInput', { read: ElementRef<HTMLElement> });

  constructor() {
    afterNextRender(() => this.nameInput()?.nativeElement.querySelector('input')?.focus());
  }

  ngOnInit(): void {
    const reward = this.reward();
    if (reward) {
      this.form.setValue({
        name: reward.name,
        description: reward.description ?? '',
        pointsCost: reward.pointsCost,
        active: reward.active,
      });
    }
  }

  submit(): void {
    this.formError.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const existing = this.reward();
    const request = this.toRequest();
    const save$ = existing
      ? this.rewards.updateReward(existing.rewardId, request)
      : this.rewards.addReward(request);

    this.submitting.set(true);
    save$.pipe(finalize(() => this.submitting.set(false))).subscribe({
      next: (reward) => this.saved.emit(reward),
      error: (error: unknown) => {
        const apiError = readApiError(error);
        if (!applyApiFieldErrors(this.form, apiError, {})) {
          this.formError.set(generalErrorKey(apiError));
        }
      },
    });
  }

  private toRequest(): RewardRequest {
    const value = this.form.getRawValue();
    return {
      name: value.name.trim(),
      description: value.description.trim() || null,
      pointsCost: Number(value.pointsCost),
      active: value.active,
    };
  }
}
