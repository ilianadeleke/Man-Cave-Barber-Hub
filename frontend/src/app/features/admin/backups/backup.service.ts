import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { silentErrors } from '../../../core/errors/error.interceptor';

export interface BackupRun {
  id: number;
  startedAt: string;
  finishedAt: string;
  status: 'SUCCESS' | 'FAILED';
  fileName: string | null;
  sizeBytes: number | null;
  errorMessage: string | null;
}

@Injectable({ providedIn: 'root' })
export class BackupService {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/backups`;

  getLatest(): Observable<BackupRun | null> {
    return this.http.get<BackupRun | null>(`${this.url}/latest`, {
      context: silentErrors(),
    });
  }

  runNow(): Observable<BackupRun> {
    return this.http.post<BackupRun>(this.url, {}, { context: silentErrors() });
  }
}
