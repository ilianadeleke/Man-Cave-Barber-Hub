import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

import { EmployeeFormDTO } from '../models/employee-form.dto';
import { BarberResponseDTO } from '../models/barber-response.dto';

@Injectable({
  providedIn: 'root',
})
export class EmployeeApiClient {
  private readonly http = inject(HttpClient);

  private readonly baseUrl = '/api/v1/barbers';

  getBarbers(): Observable<BarberResponseDTO[]> {
    return this.http.get<BarberResponseDTO[]>(this.baseUrl);
  }

  addBarber(employee: EmployeeFormDTO): Observable<BarberResponseDTO> {
    return this.http.post<BarberResponseDTO>(this.baseUrl, employee);
  }
}
