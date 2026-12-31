import { registerLocaleData } from '@angular/common';
import localeEnCa from '@angular/common/locales/en-CA';
import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { TranslateService, provideTranslateService } from '@ngx-translate/core';
import { Observable, of, throwError } from 'rxjs';
import { AccountService } from '../../../core/auth/account.service';
import { EmployeeApiClient } from '../../employees/services/employee-api-client';
import { MyAccountPage, cancelErrorKey } from './my-account-page';
import { CustomerAppointment, MyAppointments } from './my-appointments.models';
import { MyAppointmentsService } from './my-appointments.service';

function visit(id: string, changes: Partial<CustomerAppointment> = {}): CustomerAppointment {
  return {
    appointmentId: id,
    serviceName: 'Haircut',
    barberId: 'marco',
    barberName: 'Marco Rossi',
    date: '2027-01-07',
    startTime: '14:00',
    endTime: '14:45',
    durationMinutes: 45,
    price: 35,
    status: 'BOOKED',
    cancellable: true,
    cancelDeadline: '2027-01-06T14:00',
    ...changes,
  };
}

const mine: MyAppointments = {
  cancellationNoticeHours: 24,
  upcoming: [visit('next'), visit('later', { date: '2027-01-21', serviceName: 'Beard trim' })],
  history: [
    visit('cancelled', { date: '2026-12-20', status: 'CANCELLED', cancellable: false }),
    visit('past', { date: '2026-12-01', cancellable: false }),
  ],
};

interface Setup {
  getMine?: () => Observable<MyAppointments>;
  cancel?: () => Observable<CustomerAppointment>;
  photo?: string | null;
}

describe('MyAccountPage', () => {
  let fixture: ComponentFixture<MyAccountPage>;
  let getMine: ReturnType<typeof vi.fn>;
  let cancel: ReturnType<typeof vi.fn>;
  beforeAll(() => registerLocaleData(localeEnCa));

  async function open(setup: Setup = {}): Promise<HTMLElement> {
    getMine = vi.fn(setup.getMine ?? (() => of(mine)));
    cancel = vi.fn(setup.cancel ?? (() => of(visit('next', { status: 'CANCELLED' }))));
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        provideRouter([]),
        { provide: MyAppointmentsService, useValue: { getMine, cancel } },
        { provide: AccountService, useValue: { getMyProfile: () => of({ firstName: 'Alex' }) } },
        {
          provide: EmployeeApiClient,
          useValue: {
            getActiveBarbers: () =>
              of([{ barberId: 'marco', profilePhotoUrl: setup.photo ?? null }]),
          },
        },
      ],
    });
    const translate = TestBed.inject(TranslateService);
    translate.setTranslation('en', {
      customer: {
        account: {
          welcome: 'Welcome back, {{name}}.',
          next: {
            when: '{{date}} · {{time}}',
            details: '{{service}} with {{barber}} · {{minutes}} min · {{price}} before tax',
          },
          cancelUntil: 'Cancel until {{time}} on {{date}}.',
          policy: 'Up to {{hours}} hours before.',
        },
      },
    });
    translate.use('en');
    fixture = TestBed.createComponent(MyAccountPage);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  const text = (el: Element | null | undefined) => (el?.textContent ?? '').replace(/\s+/g, ' ');

  it('shows the next visit, the other upcoming visits and the history', async () => {
    const el = await open();

    expect(text(el.querySelector('.subtitle'))).toContain('Welcome back, Alex.');
    const next = el.querySelector('.next-visit');
    expect(text(next?.querySelector('h2'))).toContain('Thursday, January 7, 2027 · 2:00 p.m.');
    expect(text(next)).toContain('Haircut with Marco Rossi · 45 min · $35.00 before tax');
    expect(text(next)).toContain('Cancel until 2:00 p.m. on Jan 6, 2027.');
    expect(next?.querySelector('.initials')?.textContent).toContain('MR');

    const tables = el.querySelectorAll('table');
    expect(tables).toHaveLength(2);
    expect(text(tables[0])).toContain('Beard trim');
    expect(tables[1].querySelectorAll('tbody tr')).toHaveLength(2);
    expect(text(tables[1])).toContain('customer.account.status.cancelled');
    expect(text(tables[1])).toContain('customer.account.status.past');
    expect(text(el.querySelector('.policy'))).toContain('Up to 24 hours before.');
  });

  it('shows the barber’s photo when there is one', async () => {
    const el = await open({ photo: 'https://example.com/marco.jpg' });

    expect(el.querySelector('img.avatar')?.getAttribute('src')).toBe(
      'https://example.com/marco.jpg',
    );
  });

  it('invites the customer to book when nothing is coming up', async () => {
    const el = await open({
      getMine: () => of({ cancellationNoticeHours: 24, upcoming: [], history: [] }),
    });

    expect(text(el.querySelector('app-empty-state'))).toContain('customer.account.next.noneTitle');
    expect(el.querySelector('app-empty-state a[href="/customer/book"]')).not.toBeNull();
    expect(text(el)).toContain('customer.account.history.empty');
    expect(el.querySelector('table')).toBeNull();
  });

  it('tells the customer to call once it is too late to cancel online', async () => {
    const el = await open({
      getMine: () =>
        of({
          cancellationNoticeHours: 24,
          upcoming: [visit('next', { cancellable: false }), visit('later', { cancellable: false })],
          history: [],
        }),
    });

    expect(el.querySelector('.link-danger')).toBeNull();
    expect(text(el.querySelector('.next-visit'))).toContain('customer.account.tooLate');
    expect(text(el.querySelector('table'))).toContain('customer.account.callShop');
  });

  it('shows an error and loads again on Try again', async () => {
    let calls = 0;
    const el = await open({
      getMine: () =>
        ++calls === 1 ? throwError(() => new HttpErrorResponse({ status: 500 })) : of(mine),
    });

    expect(text(el.querySelector('[role="alert"]'))).toContain('customer.account.loadFailed');
    (el.querySelector('button.btn-secondary') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(getMine).toHaveBeenCalledTimes(2);
    expect(el.querySelector('.next-visit')).not.toBeNull();
  });

  it('asks before cancelling, then cancels and loads the list again', async () => {
    const el = await open();

    (el.querySelector('.link-danger') as HTMLButtonElement).click();
    fixture.detectChanges();
    await fixture.whenStable();
    const dialog = el.querySelector('[role="alertdialog"]');
    expect(dialog).not.toBeNull();
    expect(document.activeElement).toBe(dialog?.querySelector('.keep'));

    (dialog?.querySelector('.confirm') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(cancel).toHaveBeenCalledWith('next');
    expect(el.querySelector('[role="alertdialog"]')).toBeNull();
    expect(text(el.querySelector('[role="status"]'))).toContain('customer.account.cancelled');
    expect(getMine).toHaveBeenCalledTimes(2);
  });

  it('cancels a later visit from the table', async () => {
    const el = await open();

    (el.querySelector('table .action.delete') as HTMLButtonElement).click();
    fixture.detectChanges();
    (el.querySelector('[role="alertdialog"] .confirm') as HTMLButtonElement).click();

    expect(cancel).toHaveBeenCalledWith('later');
  });

  it('keeps the visit on Keep my visit or Escape', async () => {
    const el = await open();

    (el.querySelector('.link-danger') as HTMLButtonElement).click();
    fixture.detectChanges();
    (el.querySelector('[role="alertdialog"] .keep') as HTMLButtonElement).click();
    fixture.detectChanges();
    expect(el.querySelector('[role="alertdialog"]')).toBeNull();

    (el.querySelector('.link-danger') as HTMLButtonElement).click();
    fixture.detectChanges();
    el.querySelector('[role="alertdialog"]')?.dispatchEvent(
      new KeyboardEvent('keydown', { key: 'Escape' }),
    );
    fixture.detectChanges();

    expect(el.querySelector('[role="alertdialog"]')).toBeNull();
    expect(cancel).not.toHaveBeenCalled();
  });

  it('explains a refused cancellation in the dialog and refreshes the list', async () => {
    const el = await open({
      cancel: () => throwError(() => new HttpErrorResponse({ status: 422 })),
    });

    (el.querySelector('.link-danger') as HTMLButtonElement).click();
    fixture.detectChanges();
    (el.querySelector('[role="alertdialog"] .confirm') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(text(el.querySelector('[role="alertdialog"] [role="alert"]'))).toContain(
      'customer.account.errors.tooLate',
    );
    expect(getMine).toHaveBeenCalledTimes(2);
  });

  it('maps each refusal to its message', () => {
    expect(cancelErrorKey(409)).toBe('customer.account.errors.alreadyCancelled');
    expect(cancelErrorKey(404)).toBe('customer.account.errors.notFound');
    expect(cancelErrorKey(0)).toBe('auth.errors.unavailable');
    expect(cancelErrorKey(500)).toBe('auth.errors.generic');
  });
});
