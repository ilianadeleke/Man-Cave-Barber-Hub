import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { InvoiceDelivery, InvoiceDeliveryService } from './invoice-delivery.service';

const url = '/api/v1/invoices/appointments/a-1';
const sent: InvoiceDelivery = {
  invoiceNumber: 'INV-1000',
  email: 'alex@example.com',
  emailStatus: 'SENT',
};
const pending: InvoiceDelivery = { ...sent, emailStatus: 'PENDING' };

describe('InvoiceDeliveryService', () => {
  let http: HttpTestingController;
  let received: InvoiceDelivery[];
  let done: boolean;

  beforeEach(() => {
    vi.useFakeTimers();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    received = [];
    done = false;
  });

  afterEach(() => {
    http.verify();
    vi.useRealTimers();
  });

  function watch() {
    const subscription = TestBed.inject(InvoiceDeliveryService)
      .watch('a-1')
      .subscribe({ next: (value) => received.push(value), complete: () => (done = true) });
    vi.advanceTimersByTime(0);
    return subscription;
  }

  it('checks again until the email is sent, then stops', () => {
    watch();
    http.expectOne(url).flush(pending);
    vi.advanceTimersByTime(2000);
    http.expectOne(url).flush(sent);
    vi.advanceTimersByTime(10000);

    expect(received).toEqual([pending, sent]);
    expect(done).toBe(true);
  });

  it('stops checking when the customer leaves the page', () => {
    const subscription = watch();
    http.expectOne(url).flush(pending);
    subscription.unsubscribe();
    vi.advanceTimersByTime(10000);

    expect(received).toEqual([pending]);
  });
});
