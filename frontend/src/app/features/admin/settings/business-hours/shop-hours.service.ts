import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { environment } from '../../../../../environments/environment';
import { silentErrors } from '../../../../core/errors/error.interceptor';

export interface ShopDay {
  dayOfWeek: number;
  openTime: string | null;
  closeTime: string | null;
  closed: boolean;
}

export interface ShopClosedDate {
  closedDate: string;
  reason: string | null;
}

export interface ShopSchedule {
  weeklyHours: ShopDay[];
  closedDates: ShopClosedDate[];
}

@Injectable({ providedIn: 'root' })
export class ShopHoursService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/shop-hours`;

  get() {
    return this.http.get<ShopSchedule>(this.url, { context: silentErrors() });
  }

  save(weeklyHours: ShopDay[]) {
    return this.http.put<ShopSchedule>(this.url, { weeklyHours }, { context: silentErrors() });
  }

  addDate(closedDate: ShopClosedDate) {
    return this.http.post<ShopClosedDate>(`${this.url}/closed-dates`, closedDate, {
      context: silentErrors(),
    });
  }

  removeDate(date: string) {
    return this.http.delete<void>(`${this.url}/closed-dates/${encodeURIComponent(date)}`, {
      context: silentErrors(),
    });
  }
}
