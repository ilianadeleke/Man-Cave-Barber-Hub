import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { silentErrors } from '../errors/error.interceptor';
import { CustomerProfile, ProfileRequest, SignupRequest } from './account.models';

@Injectable({ providedIn: 'root' })
export class AccountService {
  private http = inject(HttpClient);
  private baseUrl = `${environment.apiUrl}/customers`;

  signUp(request: SignupRequest): Observable<CustomerProfile> {
    return this.http.post<CustomerProfile>(`${this.baseUrl}/signup`, request, {
      context: silentErrors(),
    });
  }

  getMyProfile(): Observable<CustomerProfile> {
    return this.http.get<CustomerProfile>(`${this.baseUrl}/me`, { context: silentErrors() });
  }

  completeProfile(request: ProfileRequest): Observable<CustomerProfile> {
    return this.http.post<CustomerProfile>(`${this.baseUrl}/me`, request, {
      context: silentErrors(),
    });
  }

  resendVerificationEmail(): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/me/verification-email`, null, {
      context: silentErrors(),
    });
  }
}
