import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { CustomerProfile, ProfileRequest, SignupRequest } from './account.models';

@Injectable({ providedIn: 'root' })
export class AccountService {
  private http = inject(HttpClient);
  private baseUrl = `${environment.apiUrl}/customers`;

  signUp(request: SignupRequest): Observable<CustomerProfile> {
    return this.http.post<CustomerProfile>(`${this.baseUrl}/signup`, request);
  }

  getMyProfile(): Observable<CustomerProfile> {
    return this.http.get<CustomerProfile>(`${this.baseUrl}/me`);
  }

  completeProfile(request: ProfileRequest): Observable<CustomerProfile> {
    return this.http.post<CustomerProfile>(`${this.baseUrl}/me`, request);
  }

  resendVerificationEmail(): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/me/verification-email`, null);
  }
}
