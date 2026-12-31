import {
  Component,
  ElementRef,
  Injector,
  afterNextRender,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '@ngx-translate/core';
import { catchError, finalize, map, of } from 'rxjs';
import { AccountService } from '../../../core/auth/account.service';
import { generalErrorKey, readApiError } from '../../../core/auth/form-errors';
import { EmptyState } from '../../../shared/components/empty-state/empty-state';
import { LoadingState } from '../../../shared/components/loading-state/loading-state';
import { DialogFocus } from '../../../shared/directives/dialog-focus';
import { LocalCurrencyPipe } from '../../../shared/pipes/local-currency.pipe';
import { LocalDatePipe } from '../../../shared/pipes/local-date.pipe';
import { displayDate } from '../../booking/slots/slot.models';
import { EmployeeApiClient } from '../../employees/services/employee-api-client';
import { CustomerAppointment, MyAppointments } from './my-appointments.models';
import { MyAppointmentsService } from './my-appointments.service';

type LoadState =
  { status: 'loading' } | { status: 'failed' } | { status: 'loaded'; data: MyAppointments };

/** An appointment with the Dates and the barber picture the template shows. */
export interface VisitView extends CustomerAppointment {
  start: Date;
  deadline: Date;
  photo: string | null;
  initials: string;
}

// CUST-06: the customer's upcoming and past visits, and cancelling one up to the shop's deadline.
@Component({
  selector: 'app-my-account-page',
  imports: [
    TranslatePipe,
    RouterLink,
    LoadingState,
    EmptyState,
    DialogFocus,
    LocalCurrencyPipe,
    LocalDatePipe,
  ],
  templateUrl: './my-account-page.html',
  styleUrls: ['../../admin/admin.css', '../../admin/admin-table.css', './my-account-page.css'],
})
export class MyAccountPage {
  private readonly api = inject(MyAppointmentsService);
  private readonly account = inject(AccountService);
  private readonly barbersApi = inject(EmployeeApiClient);
  private readonly injector = inject(Injector);
  private readonly keepButton = viewChild<ElementRef<HTMLButtonElement>>('keepButton');

  readonly state = signal<LoadState>({ status: 'loading' });
  readonly toCancel = signal<VisitView | null>(null);
  readonly cancelling = signal(false);
  readonly cancelError = signal<string | null>(null);
  readonly justCancelled = signal<VisitView | null>(null);

  // Nice to have: without them the page shows no name and initials instead of a photo.
  readonly firstName = toSignal(
    this.account.getMyProfile().pipe(
      map((profile) => profile.firstName),
      catchError(() => of(null)),
    ),
    { initialValue: null },
  );
  private readonly photos = toSignal(
    this.barbersApi.getActiveBarbers().pipe(
      map((barbers) => new Map(barbers.map((b) => [b.barberId, b.profilePhotoUrl]))),
      catchError(() => of(new Map<string, string | null>())),
    ),
    { initialValue: new Map<string, string | null>() },
  );

  private readonly data = computed(() => {
    const state = this.state();
    return state.status === 'loaded' ? state.data : null;
  });
  readonly noticeHours = computed(() => this.data()?.cancellationNoticeHours ?? 0);
  readonly upcoming = computed(() => (this.data()?.upcoming ?? []).map((a) => this.toView(a)));
  readonly next = computed(() => this.upcoming()[0] ?? null);
  readonly later = computed(() => this.upcoming().slice(1));
  readonly history = computed(() => (this.data()?.history ?? []).map((a) => this.toView(a)));

  constructor() {
    this.load();
  }

  load(): void {
    this.state.set({ status: 'loading' });
    this.api.getMine().subscribe({
      next: (data) => this.state.set({ status: 'loaded', data }),
      error: () => this.state.set({ status: 'failed' }),
    });
  }

  askCancel(visit: VisitView): void {
    this.cancelError.set(null);
    this.toCancel.set(visit);
    // The safe choice gets the focus, so Enter never cancels by mistake.
    afterNextRender(() => this.keepButton()?.nativeElement.focus(), { injector: this.injector });
  }

  keep(): void {
    if (!this.cancelling()) this.toCancel.set(null);
  }

  confirmCancel(): void {
    const visit = this.toCancel();
    if (!visit) return;

    this.cancelling.set(true);
    this.cancelError.set(null);
    this.api
      .cancel(visit.appointmentId)
      .pipe(finalize(() => this.cancelling.set(false)))
      .subscribe({
        next: () => {
          this.toCancel.set(null);
          this.justCancelled.set(visit);
          this.load();
        },
        error: (error: unknown) => {
          const status = readApiError(error).status;
          this.cancelError.set(cancelErrorKey(status));
          // The list changed behind the dialog (too late now, or cancelled in another tab).
          if (status === 409 || status === 422) this.load();
        },
      });
  }

  private toView(appointment: CustomerAppointment): VisitView {
    return {
      ...appointment,
      start: displayDate(appointment.date, appointment.startTime),
      deadline: new Date(`${appointment.cancelDeadline}:00`),
      photo: this.photos().get(appointment.barberId) ?? null,
      initials: appointment.barberName
        .split(' ')
        .map((part) => part.charAt(0))
        .join('')
        .slice(0, 2)
        .toUpperCase(),
    };
  }
}

export function cancelErrorKey(status: number): string {
  switch (status) {
    case 422:
      return 'customer.account.errors.tooLate';
    case 409:
      return 'customer.account.errors.alreadyCancelled';
    case 404:
      return 'customer.account.errors.notFound';
    default:
      return generalErrorKey({ status, fieldErrors: {} });
  }
}
