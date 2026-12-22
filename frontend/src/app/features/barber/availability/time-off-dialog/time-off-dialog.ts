import {
  Component,
  ElementRef,
  afterNextRender,
  inject,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { finalize } from 'rxjs';
import { FormField } from '../../../../shared/components/form-field/form-field';
import { DialogFocus } from '../../../../shared/directives/dialog-focus';
import {
  Message,
  TimeOff,
  TimeOffRequest,
  errorMessage,
  minutes,
  shopToday,
  timeOptions,
} from '../availability.models';
import { AvailabilityService } from '../availability.service';

interface Draft {
  startDate: string;
  endDate: string;
  fullDay: boolean;
  startTime: string;
  endTime: string;
  reason: string;
}

@Component({
  selector: 'app-time-off-dialog',
  imports: [TranslatePipe, FormField, DialogFocus],
  templateUrl: './time-off-dialog.html',
  styleUrl: './time-off-dialog.css',
})
export class TimeOffDialog {
  readonly timeOptions = timeOptions;
  private readonly api = inject(AvailabilityService);

  readonly added = output<TimeOff>();
  readonly cancelled = output<void>();

  readonly today = shopToday();
  readonly draft = signal<Draft>({
    startDate: this.today,
    endDate: this.today,
    fullDay: true,
    startTime: '',
    endTime: '',
    reason: '',
  });
  readonly submitting = signal(false);
  readonly error = signal<Message | null>(null);
  readonly warning = signal<number | null>(null);

  private readonly startInput = viewChild<ElementRef<HTMLInputElement>>('startInput');

  constructor() {
    afterNextRender(() => this.startInput()?.nativeElement.focus());
  }

  change(patch: Partial<Draft>): void {
    this.draft.update((draft) => {
      const next = { ...draft, ...patch };
      if (patch.startDate && next.endDate < patch.startDate) next.endDate = patch.startDate;
      return next;
    });
    this.error.set(null);
    this.warning.set(null);
  }

  submit(): void {
    if (this.submitting()) return;
    const problem = this.problem();
    if (problem) {
      this.error.set({ key: problem });
      return;
    }
    const request = this.request();
    this.submitting.set(true);
    if (this.warning() !== null) {
      this.add(request);
      return;
    }
    this.api.checkTimeOff(request).subscribe({
      next: ({ affectedAppointments }) => {
        if (affectedAppointments > 0) {
          this.warning.set(affectedAppointments);
          this.submitting.set(false);
        } else {
          this.add(request);
        }
      },
      error: (err: unknown) => this.fail(err),
    });
  }

  invalid(field: 'dates' | 'hours'): boolean {
    const key = this.error()?.key;
    if (!key) return false;
    return field === 'hours'
      ? key === 'availability.timeOff.errors.hours'
      : key !== 'availability.timeOff.errors.hours' && key !== 'availability.timeOff.errors.save';
  }

  private add(request: TimeOffRequest): void {
    this.api
      .addTimeOff(request)
      .pipe(finalize(() => this.submitting.set(false)))
      .subscribe({
        next: (timeOff) => this.added.emit(timeOff),
        error: (err: unknown) => this.fail(err),
      });
  }

  private fail(err: unknown): void {
    this.submitting.set(false);
    this.error.set(errorMessage(err, 'availability.timeOff.errors.save'));
  }

  private problem(): string | null {
    const draft = this.draft();
    if (!draft.startDate || !draft.endDate) return 'availability.timeOff.errors.dates';
    if (draft.startDate < this.today) return 'availability.timeOff.errors.past';
    if (draft.endDate < draft.startDate) return 'availability.timeOff.errors.order';
    if (draft.fullDay) return null;
    if (draft.startDate !== draft.endDate) return 'availability.timeOff.errors.singleDay';
    const start = minutes(draft.startTime);
    const end = minutes(draft.endTime);
    if (Number.isNaN(start) || Number.isNaN(end) || end <= start) {
      return 'availability.timeOff.errors.hours';
    }
    return null;
  }

  private request(): TimeOffRequest {
    const draft = this.draft();
    return {
      startDate: draft.startDate,
      endDate: draft.endDate,
      fullDay: draft.fullDay,
      startTime: draft.fullDay ? null : draft.startTime,
      endTime: draft.fullDay ? null : draft.endTime,
      reason: draft.reason.trim() || null,
    };
  }
}
