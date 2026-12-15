import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { BarberService, ServiceRequest } from './catalog.models';
import { silentErrors } from '../errors/error.interceptor';

@Injectable({ providedIn: 'root' })
export class CatalogService {
  private http = inject(HttpClient);
  private baseUrl = `${environment.apiUrl}/services`;

  // Public list: only the services customers can book.
  getActiveServices(context = silentErrors()): Observable<BarberService[]> {
    return this.http.get<BarberService[]>(this.baseUrl, { context });
  }

  getAllServices(): Observable<BarberService[]> {
    return this.http.get<BarberService[]>(`${this.baseUrl}/all`);
  }

  addService(request: ServiceRequest): Observable<BarberService> {
    return this.http.post<BarberService>(this.baseUrl, request);
  }

  updateService(serviceId: string, request: ServiceRequest): Observable<BarberService> {
    return this.http.put<BarberService>(`${this.baseUrl}/${serviceId}`, request);
  }

  deactivateService(serviceId: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${serviceId}`);
  }
}
