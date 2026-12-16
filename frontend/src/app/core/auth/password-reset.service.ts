import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { environment } from '../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class PasswordResetService {
  private http = inject(HttpClient);
  private url = `https://${environment.auth0.domain}/dbconnections/change_password`;

  sendResetEmail(email: string): Observable<void> {
    return this.http
      .post(
        this.url,
        {
          client_id: environment.auth0.clientId,
          connection: environment.auth0.connection,
          email,
        },
        { responseType: 'text' },
      )
      .pipe(map(() => undefined));
  }
}
