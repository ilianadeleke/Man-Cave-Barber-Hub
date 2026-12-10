import { TestBed } from '@angular/core/testing';
import { Router, UrlTree, provideRouter } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { Observable, firstValueFrom, of } from 'rxjs';
import { ROLES_CLAIM, adminGuard, hasRole } from './admin.guard';

describe('adminGuard', () => {
  function run(user: Record<string, unknown> | null) {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: AuthService, useValue: { user$: of(user) } }],
    });
    const result = TestBed.runInInjectionContext(() =>
      adminGuard({} as never, { url: '/admin/settings' } as never),
    ) as Observable<boolean | UrlTree>;
    return firstValueFrom(result);
  }

  it('lets an admin in', async () => {
    expect(await run({ [ROLES_CLAIM]: ['ADMIN'] })).toBe(true);
  });

  it('sends a barber back to the home page', async () => {
    const result = await run({ [ROLES_CLAIM]: ['BARBER'] });
    const router = TestBed.inject(Router);
    expect(router.serializeUrl(result as UrlTree)).toBe('/');
  });

  it('sends a user without roles back to the home page', async () => {
    expect(await run({})).toBeInstanceOf(UrlTree);
  });

  it('reads the roles claim safely', () => {
    expect(hasRole(null, 'ADMIN')).toBe(false);
    expect(hasRole({ [ROLES_CLAIM]: 'ADMIN' }, 'ADMIN')).toBe(false);
    expect(hasRole({ [ROLES_CLAIM]: ['CUSTOMER', 'ADMIN'] }, 'ADMIN')).toBe(true);
  });
});
