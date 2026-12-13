import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  Router,
  RouterStateSnapshot,
  UrlTree,
  provideRouter,
} from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { Observable, firstValueFrom } from 'rxjs';
import { UserRole, ROLES_CLAIM } from './authorization.config';
import { mockAuthorizationUser } from './authorization-test-support';
import { roleGuard, withPageAccess } from './role.guard';

describe('roleGuard', () => {
  function run(role: UserRole | null, path: string, missingRole = false) {
    const auth = mockAuthorizationUser(role);
    if (missingRole) auth.user$.next({ name: 'Alex', [ROLES_CLAIM]: [] });
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: AuthService, useValue: auth }],
    });
    const route = { routeConfig: { path } } as ActivatedRouteSnapshot;
    const state = { url: `/${path}` } as RouterStateSnapshot;
    return firstValueFrom(
      TestBed.runInInjectionContext(() => roleGuard(route, state)) as Observable<boolean | UrlTree>,
    );
  }

  it('permits an admin to open the admin dashboard', async () => {
    expect(await run('ADMIN', 'admin')).toBe(true);
  });

  it('permits a customer to book', async () => {
    expect(await run('CUSTOMER', 'book')).toBe(true);
  });

  it('redirects a customer from admin to the customer dashboard', async () => {
    const result = await run('CUSTOMER', 'admin');
    expect(TestBed.inject(Router).serializeUrl(result as UrlTree)).toBe('/customer?accessDenied=1');
  });

  it('redirects a barber from admin to the barber dashboard', async () => {
    const result = await run('BARBER', 'admin');
    expect(TestBed.inject(Router).serializeUrl(result as UrlTree)).toBe('/barber?accessDenied=1');
  });

  it('redirects an admin from booking to the admin dashboard', async () => {
    const result = await run('ADMIN', 'book');
    expect(TestBed.inject(Router).serializeUrl(result as UrlTree)).toBe('/admin?accessDenied=1');
  });

  it('denies an authenticated user without an application role', async () => {
    const result = await run('CUSTOMER', 'admin', true);
    expect(TestBed.inject(Router).serializeUrl(result as UrlTree)).toBe('/?accessDenied=1');
  });

  it('denies a guest if the role guard is invoked directly', async () => {
    const result = await run(null, 'admin');
    expect(TestBed.inject(Router).serializeUrl(result as UrlTree)).toBe('/?accessDenied=1');
  });

  it('rejects routes without an explicit policy', () => {
    expect(() => withPageAccess({ path: 'new-private-page' })).toThrow();
  });
});
