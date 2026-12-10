import { inject } from '@angular/core';
import { CanActivateFn, Route, Router } from '@angular/router';
import { authGuardFn } from '@auth0/auth0-angular';
import { filter, map, take } from 'rxjs';
import { accessFor, canAccess, dashboardFor } from './authorization.config';
import { AuthorizationService } from './authorization.service';

export const roleGuard: CanActivateFn = (route) => {
  const authorization = inject(AuthorizationService);
  const router = inject(Router);
  const path = '/' + (route.routeConfig?.path ?? '__unknown__');

  return authorization.state$.pipe(
    filter((state) => !state.loading),
    take(1),
    map((state) => {
      if (canAccess(path, state.role)) return true;
      return router.createUrlTree([dashboardFor(state.role)], {
        queryParams: { accessDenied: '1' },
      });
    }),
  );
};

// Attach guards from the central policy, preserving existing feature guards.
export function withPageAccess(route: Route): Route {
  const path = '/' + (route.path ?? '__unknown__');
  const access = accessFor(path);
  if (!access) throw new Error(`Missing authorization policy for ${path}`);
  if (access === 'PUBLIC') return route;
  return {
    ...route,
    canActivate: [authGuardFn, roleGuard, ...(route.canActivate ?? [])],
  };
}
