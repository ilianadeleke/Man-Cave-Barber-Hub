import { inject } from '@angular/core';
import { CanActivateFn, Route } from '@angular/router';
import { authGuardFn } from '@auth0/auth0-angular';
import { filter, map, take } from 'rxjs';
import { ErrorPageService } from '../errors/error-pages';
import { accessFor, canAccess } from './authorization.config';
import { AuthorizationService } from './authorization.service';

export const roleGuard: CanActivateFn = (route, routerState) => {
  const authorization = inject(AuthorizationService);
  const errorPages = inject(ErrorPageService);

  // eslint-disable-next-line @typescript-eslint/no-unnecessary-condition
  const segments = (route.pathFromRoot ?? [route])
    .map((item) => item.routeConfig?.path)
    .filter((segment): segment is string => !!segment);

  const path = route.routeConfig?.path === undefined ? '/__unknown__' : `/${segments.join('/')}`;

  return authorization.state$.pipe(
    filter((state) => !state.loading),
    take(1),
    map((state) => {
      if (canAccess(path, state.role)) return true;

      const access = accessFor(path);
      const requiredRole = access && access !== 'PUBLIC' ? access : null;
      return errorPages.accessDenied(routerState.url, requiredRole);
    }),
  );
};

// Attach authorization guards recursively while
// preserving existing feature guards.
export function withPageAccess(route: Route): Route {
  return applyPageAccess(route);
}

function applyPageAccess(route: Route, parentPath = ''): Route {
  const segment = route.path ?? '__unknown__';

  const path = `/${[parentPath, segment].filter(Boolean).join('/').split('/').filter(Boolean).join('/')}`;

  const access = accessFor(path);

  if (!access) {
    throw new Error(`Missing authorization policy for ${path}`);
  }

  const result: Route = { ...route };

  if (route.children) {
    result.children = route.children.map((child) => applyPageAccess(child, path));
  }

  if (access !== 'PUBLIC') {
    result.canActivate = [authGuardFn, roleGuard, ...(route.canActivate ?? [])];
  }

  return result;
}
