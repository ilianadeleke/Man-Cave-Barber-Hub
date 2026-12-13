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

  addBarber(employee: EmployeeFormDTO): Observable<BarberResponseDTO> {
    return this.http.post<BarberResponseDTO>(this.baseUrl, employee);
  }
}
