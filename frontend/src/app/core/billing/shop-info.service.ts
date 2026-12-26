import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { environment } from '../../../environments/environment';
import { silentErrors } from '../errors/error.interceptor';

export interface ShopInfo {
  businessName: string;
  phone: string;
  street: string;
  city: string;
  province: string;
  postalCode: string;
}

@Injectable({ providedIn: 'root' })
export class ShopInfoService {
  private readonly http = inject(HttpClient);
  private readonly current = signal<ShopInfo | null>(null);

  readonly info = this.current.asReadonly();
  readonly loading = signal(true);

  readonly phone = computed(() => {
    const number = this.current()?.phone;
    if (!number) return null;
    const match = /^\+1(\d{3})(\d{3})(\d{4})$/.exec(number);
    return match
      ? { key: 'shop.phone', params: { area: match[1], exchange: match[2], line: match[3] } }
      : { key: 'shop.phoneOther', params: { number } };
  });

  readonly mapUrl = computed(() => {
    const shop = this.current();
    if (!shop) return null;
    const address = `${shop.street}, ${shop.city}, ${shop.province} ${shop.postalCode}`;
    return `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(address)}`;
  });

  load(): void {
    this.http
      .get<ShopInfo | null>(`${environment.apiUrl}/invoices/shop-info`, { context: silentErrors() })
      .subscribe({
        next: (info) => {
          this.current.set(info);
          this.loading.set(false);
        },
        error: () => this.loading.set(false),
      });
  }

  set(info: ShopInfo): void {
    this.current.set(info);
    this.loading.set(false);
  }
}
