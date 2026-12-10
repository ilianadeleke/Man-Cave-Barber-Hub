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
import { ROLES_CLAIM, adminGuard } from './admin.guard';

describe('adminGuard', () => {
  function runGuard(user: Record<string, unknown> | null) {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: AuthService, useValue: { user$: of(user) } }],
    });
    const result = TestBed.runInInjectionContext(() =>
      adminGuard({} as ActivatedRouteSnapshot, { url: '/admin/services' } as RouterStateSnapshot),
    ) as Observable<boolean | UrlTree>;
    return firstValueFrom(result);
  }

  it('lets an admin through', async () => {
    expect(await runGuard({ [ROLES_CLAIM]: ['ADMIN'] })).toBe(true);
  });

  it('sends a customer back to the home page', async () => {
    const result = await runGuard({ [ROLES_CLAIM]: ['CUSTOMER'] });

    expect(TestBed.inject(Router).serializeUrl(result as UrlTree)).toBe('/');
  });

  it('sends a user without roles back to the home page', async () => {
    const result = await runGuard({});

    expect(TestBed.inject(Router).serializeUrl(result as UrlTree)).toBe('/');
  });
});
