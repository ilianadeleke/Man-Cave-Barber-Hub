import { registerLocaleData } from '@angular/common';
import localeEnCa from '@angular/common/locales/en-CA';
import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { TranslateService, provideTranslateService } from '@ngx-translate/core';
import { BehaviorSubject, Observable, of, throwError } from 'rxjs';
import { AccountService } from '../../../core/auth/account.service';
import {
  InvoiceDelivery,
  InvoiceDeliveryService,
} from '../../../core/billing/invoice-delivery.service';
import { TaxRatesService } from '../../../core/billing/tax-rates.service';
import { EmployeeApiClient } from '../../employees/services/employee-api-client';
import { SlotApiService } from '../slots/slot-api.service';
import { Appointment } from '../slots/slot.models';
import { BookingConfirmation } from './booking-confirmation';

const appointment: Appointment = {
  appointmentId: 'a-1',
  serviceId: 's-1',
  serviceName: 'Haircut',
  barberId: 'sam',
  barberName: 'Sam Fade',
  date: '2027-01-05',
  startTime: '11:00',
  endTime: '11:30',
  durationMinutes: 30,
  price: 35,
  status: 'BOOKED',
};

const delivery: InvoiceDelivery = {
  invoiceNumber: 'INV-1049',
  email: 'alex@example.com',
  emailStatus: 'SENT',
};

interface Setup {
  getAppointment?: () => Observable<Appointment>;
  firstName?: string | null;
  photo?: string | null;
  rates?: boolean;
  invoice?: () => Observable<InvoiceDelivery>;
}

describe('BookingConfirmation', () => {
  let harness: RouterTestingHarness;
  let getAppointment: ReturnType<typeof vi.fn>;
  beforeAll(() => registerLocaleData(localeEnCa));

  async function open(setup: Setup = {}) {
    getAppointment = vi.fn(setup.getAppointment ?? (() => of(appointment)));
    const firstName = setup.firstName === undefined ? 'Alex' : setup.firstName;
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        provideRouter([
          { path: 'customer/book/confirmed/:appointmentId', component: BookingConfirmation },
        ]),
        { provide: SlotApiService, useValue: { getAppointment } },
        {
          provide: AccountService,
          useValue: {
            getMyProfile: () =>
              firstName
                ? of({ firstName })
                : throwError(() => new HttpErrorResponse({ status: 404 })),
          },
        },
        {
          provide: EmployeeApiClient,
          useValue: {
            getActiveBarbers: () =>
              of([
                {
                  barberId: 'sam',
                  firstName: 'Sam',
                  lastName: 'Fade',
                  profilePhotoUrl: setup.photo ?? null,
                },
              ]),
          },
        },
        {
          provide: InvoiceDeliveryService,
          useValue: { watch: setup.invoice ?? (() => of(delivery)) },
        },
        {
          provide: TaxRatesService,
          useValue: {
            getTaxRates: () => of(setup.rates === false ? null : { gstRate: 5, qstRate: 9.975 }),
          },
        },
      ],
    });
    const translate = TestBed.inject(TranslateService);
    translate.setTranslation('en', {
      bookingConfirmation: {
        title: 'All set.',
        titleWithName: 'All set, {{name}}.',
        seeYou: 'See you {{date}} at {{time}}',
        serviceWith: '{{service}} with {{barber}}',
        priceBeforeTax: '{{price}} before tax',
        payment: 'Total {{total}} with tax',
        paymentBeforeTax: 'Total {{total}} before tax',
        invoice: {
          sending: 'Sending {{number}} to {{email}}',
          sent: 'Invoice {{number}} sent to {{email}}',
          notSent: 'Not emailed',
        },
      },
    });
    translate.use('en');
    harness = await RouterTestingHarness.create();
    await harness.navigateByUrl('/customer/book/confirmed/a-1', BookingConfirmation);
    await harness.fixture.whenStable();
    return harness.routeNativeElement as HTMLElement;
  }

  it('reads the appointment from the link and shows it', async () => {
    const el = await open();
    const text = el.textContent.replace(/\s+/g, ' ');

    expect(getAppointment).toHaveBeenCalledWith('a-1');
    expect(el.querySelector('h1')?.textContent).toContain('All set, Alex.');
    expect(text).toContain('See you Tuesday, January 5, 2027 at 11:00 a.m.');
    expect(el.querySelector('h2')?.textContent).toContain('Haircut with Sam Fade');
    expect(text).toContain('$35.00 before tax');
    expect(text).toContain('Total $40.24 with tax');
    expect(el.querySelector('.initials')?.textContent).toContain('SF');
  });

  it('tells the customer their invoice was emailed', async () => {
    const el = await open();

    expect(el.querySelector('[role="status"]')?.textContent).toContain(
      'Invoice INV-1049 sent to alex@example.com',
    );
  });

  it('says the invoice is being sent, then that it was sent', async () => {
    const invoice = new BehaviorSubject<InvoiceDelivery>({ ...delivery, emailStatus: 'PENDING' });
    const el = await open({ invoice: () => invoice });
    const notice = el.querySelector('[role="status"]');
    expect(notice?.textContent).toContain('Sending INV-1049 to alex@example.com');

    invoice.next(delivery);
    await harness.fixture.whenStable();

    expect(notice?.textContent).toContain('Invoice INV-1049 sent to alex@example.com');
  });

  it.each([
    ['the email failed', () => of<InvoiceDelivery>({ ...delivery, emailStatus: 'FAILED' })],
    ['there is no invoice', () => throwError(() => new HttpErrorResponse({ status: 404 }))],
  ])('says the invoice was not emailed when %s', async (_reason, invoice) => {
    const el = await open({ invoice });

    expect(el.querySelector('[role="status"]')?.textContent).toContain('Not emailed');
    expect(el.querySelector('h1')?.textContent).toContain('All set, Alex.');
  });

  it('says nothing about the email when it can’t check', async () => {
    const el = await open({
      invoice: () => throwError(() => new HttpErrorResponse({ status: 503 })),
    });

    expect(el.querySelector('[role="status"]')?.textContent.trim()).toBe('');
    expect(el.textContent).toContain('Total $40.24 with tax');
  });

  it('still works without the profile, the photo list or the tax rates', async () => {
    const el = await open({ firstName: null, rates: false });

    expect(el.querySelector('h1')?.textContent).toContain('All set.');
    expect(el.textContent).toContain('Total $35.00 before tax');
  });

  it('shows the barber’s photo when there is one', async () => {
    const el = await open({ photo: 'https://example.com/sam.jpg' });

    expect(el.querySelector('img.avatar')?.getAttribute('src')).toBe('https://example.com/sam.jpg');
    expect(el.querySelector('.initials')).toBeNull();
  });

  it('says it can’t find an appointment that isn’t the customer’s', async () => {
    const el = await open({
      getAppointment: () => throwError(() => new HttpErrorResponse({ status: 404 })),
    });

    expect(el.querySelector('app-empty-state')?.textContent).toContain(
      'bookingConfirmation.notFound.title',
    );
    expect(el.querySelector('a[href="/customer/book"]')).not.toBeNull();
    expect(el.querySelector('h1')).toBeNull();
  });

  it('offers Try again when the appointment can’t be loaded', async () => {
    let calls = 0;
    const el = await open({
      getAppointment: () =>
        ++calls === 1 ? throwError(() => new HttpErrorResponse({ status: 503 })) : of(appointment),
    });
    expect(el.querySelector('[role="alert"]')?.textContent).toContain(
      'bookingConfirmation.loadFailed',
    );

    el.querySelector<HTMLButtonElement>('button')?.click();
    await harness.fixture.whenStable();

    expect(el.querySelector('h1')?.textContent).toContain('All set, Alex.');
  });
});
