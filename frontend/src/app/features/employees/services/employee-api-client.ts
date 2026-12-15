import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { EmployeeFormDTO } from '../models/employee-form.dto';
import { HttpClient, HttpParams } from '@angular/common/http';
import { BarberResponseDTO } from '../models/barber-response.dto';
import { silentErrors } from '../../../core/errors/error.interceptor';

export interface CatalogServiceOption {
  serviceId: string;
  name: string;
  active: boolean;
}
export interface ActiveBarber {
  barberId: string;
  firstName: string;
  lastName: string;
  bio: string | null;
  profilePhotoUrl: string | null;
  serviceIds: string[];
}

@Injectable({
  providedIn: 'root',
})
export class EmployeeApiClient {
  private readonly http = inject(HttpClient);

  private readonly baseUrl = '/api/v1/barbers';

  getBarbers(): Observable<BarberResponseDTO[]> {
    return this.http.get<BarberResponseDTO[]>(this.baseUrl);
  }

  getServices(): Observable<CatalogServiceOption[]> {
    return this.http.get<CatalogServiceOption[]>('/api/v1/services');
  }

  getActiveBarbers(serviceId?: string): Observable<ActiveBarber[]> {
    const params = serviceId ? new HttpParams().set('serviceId', serviceId) : undefined;
    // Silent: the pages show their own message and a Try again button, so no global toast or error page.
    return this.http.get<ActiveBarber[]>(`${this.baseUrl}/active`, {
      params,
      context: silentErrors(),
    });
  }
  addBarber(employee: EmployeeFormDTO): Observable<BarberResponseDTO> {
    return this.http.post<BarberResponseDTO>(this.baseUrl, employee);
  }
}
