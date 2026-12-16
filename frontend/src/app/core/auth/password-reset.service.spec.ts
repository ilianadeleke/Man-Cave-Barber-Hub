import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../environments/environment';
import { PasswordResetService } from './password-reset.service';

describe('PasswordResetService', () => {
  let service: PasswordResetService;
  let http: HttpTestingController;
  const url = `https://${environment.auth0.domain}/dbconnections/change_password`;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(PasswordResetService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('asks Auth0 to email a reset link for the database connection', async () => {
    const result = firstValueFrom(service.sendResetEmail('alex.martin@email.com'));
    const req = http.expectOne(url);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({
      client_id: environment.auth0.clientId,
      connection: 'Username-Password-Authentication',
      email: 'alex.martin@email.com',
    });
    expect(req.request.responseType).toBe('text');
    req.flush("We've just sent you an email to reset your password.");

    expect(await result).toBeUndefined();
  });

  it('passes the Auth0 error to the page', async () => {
    const result = firstValueFrom(service.sendResetEmail('alex.martin@email.com'));
    http
      .expectOne(url)
      .flush('Too many requests', { status: 429, statusText: 'Too Many Requests' });

    await expect(result).rejects.toMatchObject({ status: 429 });
  });
});
