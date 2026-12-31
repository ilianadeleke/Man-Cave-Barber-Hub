import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { silentErrors } from '../../../core/errors/error.interceptor';
import { CustomerAppointment, MyAppointments } from './my-appointments.models';

// Errors are shown on the My account page itself (no error page, no toast).
@Injectable({ providedIn: 'root' })
export class MyAppointmentsService {
  private readonly http = inject(HttpClient);

  // Only the appointments of the customer who is logged in.
  getMine(): Observable<MyAppointments> {
    return this.http.get<MyAppointments>('/api/v1/appointments/mine', {
      context: silentErrors(),
    });
  }

  // 422: too late to cancel online. 409: already cancelled. 404: not this customer's.
  cancel(appointmentId: string): Observable<CustomerAppointment> {
    return this.http.post<CustomerAppointment>(
      `/api/v1/appointments/${encodeURIComponent(appointmentId)}/cancel`,
      null,
      { context: silentErrors() },
    );
  }
}
