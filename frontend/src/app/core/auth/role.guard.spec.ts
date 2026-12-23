import { TestBed } from '@angular/core/testing';
import {
  ActivatedRouteSnapshot,
  RedirectCommand,
  Router,
  RouterStateSnapshot,
  provideRouter,
} from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { Observable, firstValueFrom } from 'rxjs';
import { ErrorPageService } from '../errors/error-pages';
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
      TestBed.runInInjectionContext(() => roleGuard(route, state)) as Observable<
        boolean | RedirectCommand
      >,
    );
  }

  it('permits an admin to open the admin dashboard', async () => {
    expect(await run('ADMIN', 'admin')).toBe(true);
  });

  it('permits a customer to book', async () => {
    expect(await run('CUSTOMER', 'customer/book')).toBe(true);
  });

  function expectAccessDenied(
    result: boolean | RedirectCommand,
    url: string,
    role: UserRole | null,
  ) {
    expect(result).toBeInstanceOf(RedirectCommand);
    const command = result as RedirectCommand;
    expect(TestBed.inject(Router).serializeUrl(command.redirectTo)).toBe('/access-denied');
    // The denied URL stays in the address bar.
    expect(command.navigationBehaviorOptions?.skipLocationChange).toBe(true);
    expect(TestBed.inject(ErrorPageService).context()).toEqual({
      returnUrl: url,
      requiredRole: role,
      status: null,
      requestId: null,
    });
  }

  it('shows Access denied to a customer who opens the admin dashboard', async () => {
    expectAccessDenied(await run('CUSTOMER', 'admin'), '/admin', 'ADMIN');
  });

  it('shows Access denied to a barber who opens the admin dashboard', async () => {
    expectAccessDenied(await run('BARBER', 'admin'), '/admin', 'ADMIN');
  });

  it('shows Access denied to an admin who opens the booking page', async () => {
    expectAccessDenied(await run('ADMIN', 'customer/book'), '/customer/book', 'CUSTOMER');
  });

  it('denies an authenticated user without an application role', async () => {
    expectAccessDenied(await run('CUSTOMER', 'admin', true), '/admin', 'ADMIN');
  });

  it('denies a guest if the role guard is invoked directly', async () => {
    expectAccessDenied(await run(null, 'admin'), '/admin', 'ADMIN');
  });

  it('does not name a role for a path without a policy', async () => {
    expectAccessDenied(await run('CUSTOMER', 'unknown-page'), '/unknown-page', null);
  });

  it('rejects routes without an explicit policy', () => {
    expect(() => withPageAccess({ path: 'new-private-page' })).toThrow();
  });
});
