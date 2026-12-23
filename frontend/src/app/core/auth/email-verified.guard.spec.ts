import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  Router,
  RouterStateSnapshot,
  UrlTree,
  provideRouter,
} from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { Observable, firstValueFrom, of } from 'rxjs';
import { emailVerifiedGuard } from './email-verified.guard';

describe('emailVerifiedGuard', () => {
  function runGuard(user: { email_verified?: boolean } | null) {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: AuthService, useValue: { user$: of(user) } }],
    });
    const state = { url: '/customer/book' } as RouterStateSnapshot;
    const result = TestBed.runInInjectionContext(() =>
      emailVerifiedGuard({} as ActivatedRouteSnapshot, state),
    ) as Observable<boolean | UrlTree>;
    return firstValueFrom(result);
  }

  it('lets a customer with a verified email through', async () => {
    expect(await runGuard({ email_verified: true })).toBe(true);
  });

  it('sends an unverified customer to /verify-email and remembers where they were going', async () => {
    const result = await runGuard({ email_verified: false });

    const router = TestBed.inject(Router);
    expect(router.serializeUrl(result as UrlTree)).toBe(
      '/verify-email?returnUrl=%2Fcustomer%2Fbook',
    );
  });
});
