import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../../environments/environment';
import { silentErrors } from '../../../../core/errors/error.interceptor';

export const NOTICE_HOURS_MIN = 0;
export const NOTICE_HOURS_MAX = 168;

export interface CancellationPolicy {
  noticeHours: number;
  updatedAt: string;
}

// CUST-06: how long before a visit customers can still cancel online. Admin only.
@Injectable({ providedIn: 'root' })
export class CancellationPolicyService {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/shop-hours/cancellation-policy`;

  get(): Observable<CancellationPolicy> {
    return this.http.get<CancellationPolicy>(this.url, { context: silentErrors() });
  }

  save(noticeHours: number): Observable<CancellationPolicy> {
    return this.http.put<CancellationPolicy>(
      this.url,
      { noticeHours },
      { context: silentErrors() },
    );
  }
}
