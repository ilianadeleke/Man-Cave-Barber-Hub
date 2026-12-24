import {
  Component,
  DestroyRef,
  ElementRef,
  computed,
  effect,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { finalize, forkJoin } from 'rxjs';
import { Card } from '../../../../shared/components/card/card';
import { EmptyState } from '../../../../shared/components/empty-state/empty-state';
import { LoadingState } from '../../../../shared/components/loading-state/loading-state';
import { SectionHeading } from '../../../../shared/components/section-heading/section-heading';
import { LocalDatePipe } from '../../../../shared/pipes/local-date.pipe';
import { DialogFocus } from '../../../../shared/directives/dialog-focus';
import {
  DEFAULT_BREAK,
  DayProblem,
  Message,
  ShopDay,
  TimeOff,
  WorkingDay,
  dayProblem,
  errorMessage,
  isShopOpen,
  normalizeDay,
  shortTime,
  timeOptions,
} from '../availability.models';
import { AvailabilityService } from '../availability.service';
import { TimeOffDialog } from '../time-off-dialog/time-off-dialog';

export interface ShopGroup {
  from: number;
  to: number;
  hours: string | null;
}

const TOAST_MS = 4000;

@Component({
  selector: 'app-my-availability-page',
  imports: [
    DialogFocus,
    TranslatePipe,
    Card,
    EmptyState,
    LoadingState,
    SectionHeading,
    LocalDatePipe,
    TimeOffDialog,
  ],
  templateUrl: './my-availability-page.html',
  styleUrl: './my-availability-page.css',
})
export class MyAvailabilityPage {
  readonly timeOptions = timeOptions;
  private readonly api = inject(AvailabilityService);

  readonly days = signal<WorkingDay[]>([]);
  readonly timeOff = signal<TimeOff[]>([]);
  readonly shop = signal<ShopDay[]>([]);
  readonly loading = signal(true);
  readonly loadError = signal<string | null>(null);
  readonly saving = signal(false);
  readonly saveError = signal<Message | null>(null);
  readonly confirmCount = signal<number | null>(null);
  readonly dialogOpen = signal(false);
  readonly removing = signal<string | null>(null);
  readonly timeOffError = signal<string | null>(null);
  readonly toast = signal<string | null>(null);

  readonly problems = computed<(DayProblem | null)[]>(() =>
    this.days().map((day) => dayProblem(day, this.shopDay(day.dayOfWeek))),
  );
  readonly invalid = computed(() => this.problems().some((problem) => problem !== null));
  readonly shopGroups = computed<ShopGroup[]>(() => {
    const groups: ShopGroup[] = [];
    for (const day of [...this.shop()].sort((a, b) => a.dayOfWeek - b.dayOfWeek)) {
      const hours = isShopOpen(day)
        ? `${shortTime(day.openTime)}–${shortTime(day.closeTime)}`
        : null;
      const last = groups.at(-1);
      if (last && last.hours === hours && last.to === day.dayOfWeek - 1) {
        last.to = day.dayOfWeek;
      } else {
        groups.push({ from: day.dayOfWeek, to: day.dayOfWeek, hours });
      }
    }
    return groups;
  });

  private readonly confirmCancel = viewChild<ElementRef<HTMLButtonElement>>('confirmCancel');
  private readonly addTimeOffButton = viewChild<ElementRef<HTMLButtonElement>>('addTimeOffButton');
  private toastTimer: ReturnType<typeof setTimeout> | undefined;

  constructor() {
    inject(DestroyRef).onDestroy(() => clearTimeout(this.toastTimer));
    effect(() => this.confirmCancel()?.nativeElement.focus());
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.loadError.set(null);
    forkJoin({ availability: this.api.getMine(), shop: this.api.getShopHours() })
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: ({ availability, shop }) => {
          this.days.set(availability.weeklyHours.map(normalizeDay));
          this.timeOff.set(availability.timeOff);
          this.shop.set(shop);
        },
        error: () => this.loadError.set('availability.errors.load'),
      });
  }

  toggleDay(dayOfWeek: number, working: boolean): void {
    const shop = this.shopDay(dayOfWeek);
    this.changeDay(dayOfWeek, (day) =>
      working && !day.startTime && !day.endTime && isShopOpen(shop)
        ? { working, startTime: shortTime(shop.openTime), endTime: shortTime(shop.closeTime) }
        : { working },
    );
  }

  setTime(
    dayOfWeek: number,
    field: 'startTime' | 'endTime' | 'breakStart' | 'breakEnd',
    value: string,
  ): void {
    this.changeDay(dayOfWeek, () => ({ [field]: value || null }));
  }

  addBreak(dayOfWeek: number): void {
    this.changeDay(dayOfWeek, () => ({
      breakStart: DEFAULT_BREAK.start,
      breakEnd: DEFAULT_BREAK.end,
    }));
  }

  removeBreak(dayOfWeek: number): void {
    this.changeDay(dayOfWeek, () => ({ breakStart: null, breakEnd: null }));
  }

  invalidField(problem: DayProblem | null, field: DayProblem['field']): boolean {
    return !!problem && (problem.field === field || problem.field === 'day');
  }

  save(): void {
    if (this.saving() || this.invalid()) return;
    this.saveError.set(null);
    this.saving.set(true);
    const days = this.payload();
    this.api.checkWeek(days).subscribe({
      next: ({ affectedAppointments }) => {
        if (affectedAppointments > 0) {
          this.saving.set(false);
          this.confirmCount.set(affectedAppointments);
        } else {
          this.persist(days);
        }
      },
      error: (err: unknown) => {
        this.saving.set(false);
        this.saveError.set(errorMessage(err, 'availability.errors.save'));
      },
    });
  }

  confirmSave(): void {
    this.confirmCount.set(null);
    this.saving.set(true);
    this.persist(this.payload());
  }

  cancelSave(): void {
    this.confirmCount.set(null);
  }

  openTimeOff(): void {
    this.timeOffError.set(null);
    this.dialogOpen.set(true);
  }

  closeTimeOff(): void {
    this.dialogOpen.set(false);
    this.addTimeOffButton()?.nativeElement.focus();
  }

  timeOffAdded(timeOff: TimeOff): void {
    this.closeTimeOff();
    this.timeOff.update((items) =>
      [...items, timeOff].sort((a, b) => a.startDate.localeCompare(b.startDate)),
    );
    this.showToast('availability.timeOff.added');
  }

  removeTimeOff(timeOffId: string): void {
    if (this.removing()) return;
    this.timeOffError.set(null);
    this.removing.set(timeOffId);
    this.api
      .removeTimeOff(timeOffId)
      .pipe(finalize(() => this.removing.set(null)))
      .subscribe({
        next: () => {
          this.timeOff.update((items) => items.filter((item) => item.timeOffId !== timeOffId));
          this.showToast('availability.timeOff.removed');
        },
        error: () => this.timeOffError.set('availability.timeOff.errors.remove'),
      });
  }

  private persist(days: WorkingDay[]): void {
    this.api
      .saveWeek(days)
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: (availability) => {
          this.days.set(availability.weeklyHours.map(normalizeDay));
          this.showToast('availability.saved');
        },
        error: (err: unknown) => this.saveError.set(errorMessage(err, 'availability.errors.save')),
      });
  }

  private payload(): WorkingDay[] {
    return this.days().map((day) =>
      day.working
        ? day
        : {
            dayOfWeek: day.dayOfWeek,
            working: false,
            startTime: null,
            endTime: null,
            breakStart: null,
            breakEnd: null,
          },
    );
  }

  private changeDay(dayOfWeek: number, patch: (day: WorkingDay) => Partial<WorkingDay>): void {
    this.saveError.set(null);
    this.days.update((days) =>
      days.map((day) => (day.dayOfWeek === dayOfWeek ? { ...day, ...patch(day) } : day)),
    );
  }

  private shopDay(dayOfWeek: number): ShopDay | undefined {
    return this.shop().find((day) => day.dayOfWeek === dayOfWeek);
  }

  private showToast(key: string): void {
    clearTimeout(this.toastTimer);
    this.toast.set(key);
    this.toastTimer = setTimeout(() => this.toast.set(null), TOAST_MS);
  }
}
