import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../../environments/environment';
import { ShopBillingSettings, ShopBillingSettingsRequest } from './billing-settings.models';

@Injectable({ providedIn: 'root' })
export class BillingSettingsService {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/invoices/settings`;

  /** null (204) until the admin saves the billing information once. */
  get(): Observable<ShopBillingSettings | null> {
    return this.http.get<ShopBillingSettings | null>(this.url);
  }

  save(request: ShopBillingSettingsRequest): Observable<ShopBillingSettings> {
    return this.http.put<ShopBillingSettings>(this.url, request);
  }
}
