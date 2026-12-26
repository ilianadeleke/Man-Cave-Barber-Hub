import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import { InvoiceDeliveryService } from './invoice-delivery.service';

describe('InvoiceDeliveryService', () => {
  it('asks where the invoice of an appointment was sent', async () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    const http = TestBed.inject(HttpTestingController);
    const delivery = { invoiceNumber: 'INV-1000', email: 'alex@example.com', emailSent: true };

    const result = firstValueFrom(TestBed.inject(InvoiceDeliveryService).forAppointment('a-1'));
    http.expectOne('/api/v1/invoices/appointments/a-1').flush(delivery);

    expect(await result).toEqual(delivery);
    http.verify();
  });
});
