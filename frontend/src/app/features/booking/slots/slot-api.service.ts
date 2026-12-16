import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { silentErrors } from '../../../core/errors/error.interceptor';
import { SlotsResponse } from './slot.models';

@Injectable({ providedIn: 'root' })
export class SlotApiService {
  private readonly http = inject(HttpClient);

  // barberId null means "No preference". Errors are shown in the time step, not as an error page.
  getFreeSlots(
    serviceId: string,
    barberId: string | null,
    date: string,
  ): Observable<SlotsResponse> {
    let params = new HttpParams().set('serviceId', serviceId).set('date', date);
    if (barberId) params = params.set('barberId', barberId);
    return this.http.get<SlotsResponse>('/api/v1/appointments/slots', {
      params,
      context: silentErrors(),
    });
  }
}
