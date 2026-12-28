import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, exhaustMap, takeWhile, timer } from 'rxjs';
import { environment } from '../../../environments/environment';
import { silentErrors } from '../errors/error.interceptor';

export interface InvoiceDelivery {
  invoiceNumber: string;
  email: string | null;
  emailStatus: 'PENDING' | 'SENT' | 'FAILED';
}

const CHECK_EVERY_MS = 2000;

@Injectable({ providedIn: 'root' })
export class InvoiceDeliveryService {
  private readonly http = inject(HttpClient);

  watch(appointmentId: string): Observable<InvoiceDelivery> {
    return timer(0, CHECK_EVERY_MS).pipe(
      exhaustMap(() => this.forAppointment(appointmentId)),
      takeWhile((invoice) => invoice.emailStatus === 'PENDING', true),
    );
  }

  private forAppointment(appointmentId: string): Observable<InvoiceDelivery> {
    return this.http.get<InvoiceDelivery>(
      `${environment.apiUrl}/invoices/appointments/${encodeURIComponent(appointmentId)}`,
      { context: silentErrors() },
    );
  }
}
