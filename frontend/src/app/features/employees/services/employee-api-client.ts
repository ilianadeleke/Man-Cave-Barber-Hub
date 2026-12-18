import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { EmployeeFormDTO } from '../models/employee-form.dto';
import { HttpClient, HttpParams } from '@angular/common/http';
import { BarberResponseDTO } from '../models/barber-response.dto';
import { CatalogService } from '../../../core/catalog/catalog.service';
import { silentErrors } from '../../../core/errors/error.interceptor';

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
  bio: string | null;
  profilePhotoUrl: string | null;
  serviceIds: string[];
}

@Injectable({
  providedIn: 'root',
})
export class EmployeeApiClient {
  private readonly http = inject(HttpClient);
  private readonly catalog = inject(CatalogService);

  private readonly baseUrl = '/api/v1/barbers';

  getBarbers(): Observable<BarberResponseDTO[]> {
    return this.http.get<BarberResponseDTO[]>(this.baseUrl, { context: silentErrors() });
  }

  getServices(): Observable<CatalogServiceOption[]> {
    return this.catalog.getActiveServices();
  }

  getActiveBarbers(serviceId?: string): Observable<ActiveBarber[]> {
    const params = serviceId ? new HttpParams().set('serviceId', serviceId) : undefined;
    // Silent: the pages show their own message and a Try again button, so no global toast or error page.
    return this.http.get<ActiveBarber[]>(`${this.baseUrl}/active`, {
      params,
      context: silentErrors(),
    });
  }

  updateBarber(id: string, employee: EmployeeFormDTO): Observable<BarberResponseDTO> {
    return this.http.put<BarberResponseDTO>(`${this.baseUrl}/${id}`, employee, {
      context: silentErrors(),
    });
  }

  uploadPhoto(id: string, file: File): Observable<BarberResponseDTO> {
    const body = new FormData();
    body.append('file', file);
    return this.http.put<BarberResponseDTO>(`${this.baseUrl}/${id}/photo`, body, {
      context: silentErrors(),
    });
  }

  removePhoto(id: string): Observable<BarberResponseDTO> {
    return this.http.delete<BarberResponseDTO>(`${this.baseUrl}/${id}/photo`, {
      context: silentErrors(),
    });
  }

  previewDeactivation(id: string): Observable<DeactivationPreview> {
    return this.http.get<DeactivationPreview>(`${this.baseUrl}/${id}/deactivation-preview`, {
      context: silentErrors(),
    });
  }

  deactivateBarber(id: string, confirmUpcoming: boolean): Observable<BarberResponseDTO> {
    return this.http.delete<BarberResponseDTO>(`${this.baseUrl}/${id}`, {
      params: { confirmUpcoming },
      context: silentErrors(),
    });
  }

  addBarber(employee: EmployeeFormDTO): Observable<BarberResponseDTO> {
    return this.http.post<BarberResponseDTO>(this.baseUrl, employee, { context: silentErrors() });
  }
}
