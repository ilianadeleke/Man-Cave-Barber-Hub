import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { silentErrors } from '../errors/error.interceptor';

export interface TaxRates {
  gstRate: number;
  qstRate: number;
}

@Injectable({ providedIn: 'root' })
export class TaxRatesService {
  private http = inject(HttpClient);

  getTaxRates(): Observable<TaxRates | null> {
    return this.http.get<TaxRates | null>(`${environment.apiUrl}/invoices/tax-rates`, {
      context: silentErrors(),
    });
  }
}
