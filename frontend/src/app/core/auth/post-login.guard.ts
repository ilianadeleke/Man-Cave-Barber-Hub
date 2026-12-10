import { HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { CanActivateFn, Router, UrlTree } from '@angular/router';
import { Observable, catchError, filter, map, of, switchMap, take } from 'rxjs';
import { AccountService } from './account.service';
import { dashboardFor } from './authorization.config';
import { AuthorizationService } from './authorization.service';

/**
 * MCBH-16: used on /welcome, where Auth0 sends the user after login.
 * It never shows a page: it always redirects to the dashboard for the user's role.
 */
export const postLoginGuard: CanActivateFn = (): Observable<UrlTree> => {
  const authorization = inject(AuthorizationService);
  const accounts = inject(AccountService);
  const router = inject(Router);

  return authorization.state$.pipe(
    filter((state) => !state.loading),
    take(1),
    switchMap((state) => {
      if (!state.authenticated) return of(router.parseUrl('/login'));

      const dashboard = router.parseUrl(dashboardFor(state.role));
      if (state.role !== 'CUSTOMER') return of(dashboard);

      // A customer who used "Continue with Google" but never finished signup has no profile yet.
      return accounts.getMyProfile().pipe(
        map(() => dashboard),
        catchError((error: unknown) =>
          of(
            error instanceof HttpErrorResponse && error.status === 404
              ? router.parseUrl('/signup/complete')
              : dashboard,
          ),
        ),
      );
    }),
  );
};
