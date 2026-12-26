import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { silentErrors } from '../errors/error.interceptor';

export interface InvoiceDelivery {
  invoiceNumber: string;
  email: string | null;
  emailSent: boolean;
}

@Injectable({ providedIn: 'root' })
export class InvoiceDeliveryService {
  private readonly http = inject(HttpClient);

  forAppointment(appointmentId: string): Observable<InvoiceDelivery> {
    return this.http.get<InvoiceDelivery>(
      `${environment.apiUrl}/invoices/appointments/${encodeURIComponent(appointmentId)}`,
      { context: silentErrors() },
    );
  }
}
