import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { silentErrors } from '../errors/error.interceptor';

/** Tax rates in percent, as the admin saved them in Settings > Billing. */
export interface TaxRates {
  gstRate: number;
  qstRate: number;
}

@Injectable({ providedIn: 'root' })
export class TaxRatesService {
  private http = inject(HttpClient);

  /** Public. Gives null until the admin saves the billing information (204). */
  getTaxRates(): Observable<TaxRates | null> {
    return this.http.get<TaxRates | null>(`${environment.apiUrl}/invoices/tax-rates`, {
      context: silentErrors(),
    });
  }
}
