import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { silentErrors } from '../errors/error.interceptor';

export const INVOICE_EMAIL_MAX_LENGTH = 254;

export interface InvoiceSummary {
  invoiceId: string;
  invoiceNumber: string;
  customerName: string | null;
  customerEmail: string | null;
  appointmentDate: string;
  startTime: string;
  serviceName: string;
  barberName: string;
  total: number;
  emailStatus: 'PENDING' | 'SENT' | 'FAILED';
}

export interface InvoiceSearch {
  invoices: InvoiceSummary[];
  more: boolean;
}

@Injectable({ providedIn: 'root' })
export class InvoicesService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/invoices`;

  search(text: string, date: string): Observable<InvoiceSearch> {
    let params = new HttpParams();
    if (text) params = params.set('search', text);
    if (date) params = params.set('date', date);
    return this.http.get<InvoiceSearch>(this.baseUrl, { params, context: silentErrors() });
  }

  resend(invoiceId: string, email: string): Observable<InvoiceSummary> {
    return this.http.post<InvoiceSummary>(
      `${this.baseUrl}/${encodeURIComponent(invoiceId)}/resend`,
      { email },
      { context: silentErrors() },
    );
  }
}

export function resendErrorKey(status: number): string {
  if (status === 409) return 'admin.invoices.errors.stillSending';
  if (status === 0 || status === 503) return 'auth.errors.unavailable';
  return 'admin.invoices.errors.notSent';
}
