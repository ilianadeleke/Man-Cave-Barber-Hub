import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import { SILENT_ERRORS } from '../errors/error.interceptor';
import { CustomerProfile, SignupRequest } from './account.models';
import { AccountService } from './account.service';

describe('AccountService', () => {
  let service: AccountService;
  let http: HttpTestingController;

  const profile: CustomerProfile = {
    customerId: 'c-1',
    firstName: 'Alex',
    lastName: 'Martin',
    email: 'alex.martin@email.com',
    phoneNumber: '+15145550123',
    preferredLanguage: 'EN',
    registeredOn: '2026-12-07',
    emailVerified: false,
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AccountService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('posts the sign-up form to /api/v1/customers/signup', async () => {
    const request: SignupRequest = {
      firstName: 'Alex',
      lastName: 'Martin',
      email: 'alex.martin@email.com',
      phoneNumber: '514-555-0123',
      password: 'S3cure-pass!',
      preferredLanguage: 'FR',
    };

    const result = firstValueFrom(service.signUp(request));
    const req = http.expectOne('/api/v1/customers/signup');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(request);
    req.flush(profile);

    expect(await result).toEqual(profile);
  });

  it('gets the logged-in customer profile', async () => {
    const result = firstValueFrom(service.getMyProfile());
    const req = http.expectOne('/api/v1/customers/me');
    expect(req.request.method).toBe('GET');
    req.flush(profile);

    expect(await result).toEqual(profile);
  });

  it('completes the profile of a Google user', async () => {
    const result = firstValueFrom(
      service.completeProfile({
        firstName: 'Alex',
        lastName: 'Martin',
        phoneNumber: '514-555-0123',
        preferredLanguage: 'EN',
      }),
    );
    const req = http.expectOne('/api/v1/customers/me');
    expect(req.request.method).toBe('POST');
    req.flush(profile);

    expect(await result).toEqual(profile);
  });

  it('asks for the verification email again', async () => {
    const result = firstValueFrom(service.resendVerificationEmail());
    const req = http.expectOne('/api/v1/customers/me/verification-email');
    expect(req.request.method).toBe('POST');
    req.flush(null, { status: 202, statusText: 'Accepted' });

    await result;
  });

  it('shows its errors on the page instead of in a toast', () => {
    service.signUp({} as SignupRequest).subscribe({ error: () => undefined });
    service.getMyProfile().subscribe({ error: () => undefined });
    service.resendVerificationEmail().subscribe({ error: () => undefined });

    for (const req of http.match(() => true)) {
      expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
      req.flush(null, { status: 500, statusText: 'Server Error' });
    }
  });
});
