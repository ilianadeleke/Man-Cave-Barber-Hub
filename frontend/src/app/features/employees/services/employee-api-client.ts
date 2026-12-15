import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import { EmployeeFormDTO } from '../models/employee-form.dto';
import { BarberResponseDTO } from '../models/barber-response.dto';

export interface CatalogServiceOption {
  serviceId: string;
  name: string;
  active: boolean;
}
export interface DeactivationPreview {
  upcomingAppointments: number;
}

export interface ActiveBarber {
  barberId: string;
  firstName: string;
  lastName: string;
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

  getActiveBarbers(): Observable<ActiveBarber[]> {
    return this.http.get<ActiveBarber[]>(`${this.baseUrl}/active`);
  }

  updateBarber(id: string, employee: EmployeeFormDTO): Observable<BarberResponseDTO> {
    return this.http.put<BarberResponseDTO>(`${this.baseUrl}/${id}`, employee);
  }

  previewDeactivation(id: string): Observable<DeactivationPreview> {
    return this.http.get<DeactivationPreview>(`${this.baseUrl}/${id}/deactivation-preview`);
  }

  deactivateBarber(id: string, confirmUpcoming: boolean): Observable<BarberResponseDTO> {
    return this.http.delete<BarberResponseDTO>(`${this.baseUrl}/${id}`, {
      params: { confirmUpcoming },
    });
  }

  addBarber(employee: EmployeeFormDTO): Observable<BarberResponseDTO> {
    return this.http.post<BarberResponseDTO>(this.baseUrl, employee);
  }
}
