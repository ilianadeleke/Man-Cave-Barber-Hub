import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { SILENT_ERRORS } from '../../../core/errors/error.interceptor';
import { BackupService } from './backup.service';

describe('BackupService', () => {
  let service: BackupService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(BackupService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('shows its errors in the backups card instead of in a toast', () => {
    service.getLatest().subscribe({ error: () => undefined });
    service.runNow().subscribe({ error: () => undefined });

    for (const req of http.match(() => true)) {
      expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
      req.flush(null, { status: 500, statusText: 'Server Error' });
    }
  });
});
