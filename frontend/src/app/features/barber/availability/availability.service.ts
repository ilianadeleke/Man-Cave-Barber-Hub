import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { map } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { silentErrors } from '../../../core/errors/error.interceptor';
import {
  Availability,
  ConflictCheck,
  ShopDay,
  TimeOff,
  TimeOffRequest,
  WorkingDay,
} from './availability.models';

@Injectable({ providedIn: 'root' })
export class AvailabilityService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/barbers/me`;

  getMine() {
    return this.http.get<Availability>(`${this.url}/availability`, { context: silentErrors() });
  }

  checkWeek(days: WorkingDay[]) {
    return this.http.post<ConflictCheck>(
      `${this.url}/availability/check`,
      { days },
      { context: silentErrors() },
    );
  }

  saveWeek(days: WorkingDay[]) {
    return this.http.put<Availability>(
      `${this.url}/availability`,
      { days },
      { context: silentErrors() },
    );
  }

  checkTimeOff(request: TimeOffRequest) {
    return this.http.post<ConflictCheck>(`${this.url}/time-off/check`, request, {
      context: silentErrors(),
    });
  }

  addTimeOff(request: TimeOffRequest) {
    return this.http.post<TimeOff>(`${this.url}/time-off`, request, { context: silentErrors() });
  }

  removeTimeOff(timeOffId: string) {
    return this.http.delete<void>(`${this.url}/time-off/${encodeURIComponent(timeOffId)}`, {
      context: silentErrors(),
    });
  }

  getShopHours() {
    return this.http
      .get<{ weeklyHours: ShopDay[] }>(`${environment.apiUrl}/shop-hours`, {
        context: silentErrors(),
      })
      .pipe(map((schedule) => schedule.weeklyHours));
  }
}
