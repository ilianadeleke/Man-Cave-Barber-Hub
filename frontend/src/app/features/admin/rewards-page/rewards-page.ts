import {
  Component,
  ElementRef,
  Injector,
  afterNextRender,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { finalize } from 'rxjs';
import { applyApiFieldErrors, generalErrorKey, readApiError } from '../../../core/auth/form-errors';
import { wholeNumber } from '../../../core/catalog/catalog.models';
import {
  EARNING_METHODS,
  EARNING_POINTS_MAX,
  EARNING_POINTS_MIN,
  EarningMethod,
  Reward,
} from '../../../core/rewards/rewards.models';
import { RewardsService } from '../../../core/rewards/rewards.service';
import { Card } from '../../../shared/components/card/card';
import { EmptyState } from '../../../shared/components/empty-state/empty-state';
import { FormInput } from '../../../shared/components/form-input/form-input';
import { LoadingState } from '../../../shared/components/loading-state/loading-state';
import { SectionHeading } from '../../../shared/components/section-heading/section-heading';
import { DialogFocus } from '../../../shared/directives/dialog-focus';
import { RewardFormDialog } from '../reward-form-dialog/reward-form-dialog';

interface FormDialogState {
  reward: Reward | null;
}

/** REWARD-02 (MCBH-53): the admin sets how points are earned and which rewards exist. */
@Component({
  imports: [
    ReactiveFormsModule,
    TranslatePipe,
    Card,
    DialogFocus,
    EmptyState,
    FormInput,
    LoadingState,
    RewardFormDialog,
    SectionHeading,
  ],
  selector: 'app-rewards-page',
  styleUrls: ['../admin.css', '../admin-table.css', './rewards-page.css'],
  templateUrl: './rewards-page.html',
})
export class RewardsPage {
  private rewardsApi = inject(RewardsService);
  private fb = inject(NonNullableFormBuilder);
  private injector = inject(Injector);

  readonly methods = EARNING_METHODS;
  readonly pointsMin = EARNING_POINTS_MIN;
  readonly pointsMax = EARNING_POINTS_MAX;

  // --- How points are earned ---
  readonly ruleForm = this.fb.group({
    method: ['VISIT' as EarningMethod, Validators.required],
    points: [
      null as number | null,
      [
        Validators.required,
        wholeNumber,
        Validators.min(EARNING_POINTS_MIN),
        Validators.max(EARNING_POINTS_MAX),
      ],
    ],
  });
  readonly ruleLoading = signal(true);
  readonly ruleLoadError = signal<string | null>(null);
  readonly ruleSaving = signal(false);
  readonly ruleSaved = signal(false);
  readonly ruleError = signal<string | null>(null);

  // --- Rewards ---
  readonly rewards = signal<Reward[]>([]);
  readonly loading = signal(true);
  readonly loadError = signal<string | null>(null);
  readonly formDialog = signal<FormDialogState | null>(null);
  readonly togglingId = signal<string | null>(null);
  readonly rowError = signal<{ rewardId: string; key: string } | null>(null);

  readonly toRemove = signal<Reward | null>(null);
  readonly removing = signal(false);
  readonly removeError = signal<string | null>(null);

  private readonly cancelRemoveButton =
    viewChild<ElementRef<HTMLButtonElement>>('cancelRemoveButton');

  constructor() {
    this.rewardsApi
      .getEarningRule()
      .pipe(finalize(() => this.ruleLoading.set(false)))
      .subscribe({
        next: (rule) => this.ruleForm.setValue({ method: rule.method, points: rule.points }),
        error: (error: unknown) => this.ruleLoadError.set(generalErrorKey(readApiError(error))),
      });

    this.rewardsApi
      .getAllRewards()
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (rewards) => this.rewards.set(sortRewards(rewards)),
        error: (error: unknown) => this.loadError.set(generalErrorKey(readApiError(error))),
      });
  }

  saveRule(): void {
    this.ruleSaved.set(false);
    this.ruleError.set(null);
    if (this.ruleForm.invalid) {
      this.ruleForm.markAllAsTouched();
      return;
    }

    const value = this.ruleForm.getRawValue();
    this.ruleSaving.set(true);
    this.rewardsApi
      .saveEarningRule({ method: value.method, points: Number(value.points) })
      .pipe(finalize(() => this.ruleSaving.set(false)))
      .subscribe({
        next: (rule) => {
          this.ruleForm.setValue({ method: rule.method, points: rule.points });
          this.ruleForm.markAsPristine();
          this.ruleSaved.set(true);
        },
        error: (error: unknown) => {
          const apiError = readApiError(error);
          if (!applyApiFieldErrors(this.ruleForm, apiError, {})) {
            this.ruleError.set(generalErrorKey(apiError));
          }
        },
      });
  }

  openAdd(): void {
    this.formDialog.set({ reward: null });
  }

  openEdit(reward: Reward): void {
    this.formDialog.set({ reward });
  }

  closeForm(): void {
    this.formDialog.set(null);
  }

  onSaved(saved: Reward): void {
    this.replace(saved);
    this.closeForm();
  }

  toggle(reward: Reward): void {
    this.rowError.set(null);
    this.togglingId.set(reward.rewardId);
    this.rewardsApi
      .changeRewardStatus(reward.rewardId, !reward.active)
      .pipe(finalize(() => this.togglingId.set(null)))
      .subscribe({
        next: (changed) => this.replace(changed),
        error: (error: unknown) =>
          this.rowError.set({
            rewardId: reward.rewardId,
            key: generalErrorKey(readApiError(error)),
          }),
      });
  }

  askRemove(reward: Reward): void {
    this.removeError.set(null);
    this.toRemove.set(reward);
    afterNextRender(() => this.cancelRemoveButton()?.nativeElement.focus(), {
      injector: this.injector,
    });
  }

  cancelRemove(): void {
    this.toRemove.set(null);
  }

  confirmRemove(): void {
    const reward = this.toRemove();
    if (!reward) return;

    this.removing.set(true);
    this.removeError.set(null);
    this.rewardsApi
      .removeReward(reward.rewardId)
      .pipe(finalize(() => this.removing.set(false)))
      .subscribe({
        next: () => {
          this.rewards.update((rewards) => rewards.filter((r) => r.rewardId !== reward.rewardId));
          this.toRemove.set(null);
        },
        error: (error: unknown) => this.removeError.set(generalErrorKey(readApiError(error))),
      });
  }

  private replace(reward: Reward): void {
    this.rewards.update((rewards) =>
      sortRewards([...rewards.filter((r) => r.rewardId !== reward.rewardId), reward]),
    );
  }
}

/** Cheapest first, then by name: the same order as the API. */
function sortRewards(rewards: Reward[]): Reward[] {
  return [...rewards].sort((a, b) => a.pointsCost - b.pointsCost || a.name.localeCompare(b.name));
}
