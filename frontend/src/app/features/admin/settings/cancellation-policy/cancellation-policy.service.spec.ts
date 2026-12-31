import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../../../environments/environment';
import { SILENT_ERRORS } from '../../../../core/errors/error.interceptor';
import { CancellationPolicyService } from './cancellation-policy.service';

describe('CancellationPolicyService', () => {
  let service: CancellationPolicyService;
  let http: HttpTestingController;
  const url = `${environment.apiUrl}/shop-hours/cancellation-policy`;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(CancellationPolicyService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('reads and saves the notice, showing errors in the form', () => {
    service.get().subscribe();
    const get = http.expectOne(url);
    expect(get.request.method).toBe('GET');
    expect(get.request.context.get(SILENT_ERRORS)).toBe(true);
    get.flush({ noticeHours: 24, updatedAt: '' });

    service.save(48).subscribe();
    const put = http.expectOne(url);
    expect(put.request.method).toBe('PUT');
    expect(put.request.body).toEqual({ noticeHours: 48 });
    expect(put.request.context.get(SILENT_ERRORS)).toBe(true);
    put.flush({ noticeHours: 48, updatedAt: '' });
  });
});
