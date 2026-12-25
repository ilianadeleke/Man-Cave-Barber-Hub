import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../../environments/environment';
import { silentErrors } from '../../../../core/errors/error.interceptor';
import {
  ShopBillingSettings,
  ShopBillingSettingsRequest,
  StoredBillingSettings,
} from './billing-settings.models';

/** The billing form shows its own errors (under each field), so these calls skip the toast. */
@Injectable({ providedIn: 'root' })
export class BillingSettingsService {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/invoices/settings`;

  /** null (204) until the admin saves the billing information once. */
  get(): Observable<StoredBillingSettings | null> {
    return this.http.get<StoredBillingSettings | null>(this.url, { context: silentErrors() });
  }

  save(request: ShopBillingSettingsRequest): Observable<ShopBillingSettings> {
    return this.http.put<ShopBillingSettings>(this.url, request, { context: silentErrors() });
  }
}
