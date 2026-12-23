import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { silentErrors } from '../../../core/errors/error.interceptor';
import { Appointment, AppointmentRequest, WeekSlots } from './slot.models';

// Errors are shown on the booking page, so the customer keeps their choices (no error page, no toast).
@Injectable({ providedIn: 'root' })
export class SlotApiService {
  private readonly http = inject(HttpClient);

  // Seven days from `from`, for every barber who offers the service.
  getWeek(serviceId: string, from: string): Observable<WeekSlots> {
    const params = new HttpParams().set('serviceId', serviceId).set('from', from);
    return this.http.get<WeekSlots>('/api/v1/appointments/slots/week', {
      params,
      context: silentErrors(),
    });
  }

  book(request: AppointmentRequest): Observable<Appointment> {
    return this.http.post<Appointment>('/api/v1/appointments', request, {
      context: silentErrors(),
    });
  }

  // Only the customer who booked it gets it; anyone else gets 404.
  getAppointment(appointmentId: string): Observable<Appointment> {
    return this.http.get<Appointment>(`/api/v1/appointments/${encodeURIComponent(appointmentId)}`, {
      context: silentErrors(),
    });
  }
}
