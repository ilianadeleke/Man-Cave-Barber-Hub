import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { map, take } from 'rxjs';

/** Custom claim the Auth0 Post-Login Action puts in the ID token (docs/operations/auth0/post-login-action.js). */
export const ROLES_CLAIM = 'https://mancave-barberhub/roles';

export function hasRole(user: Record<string, unknown> | null | undefined, role: string): boolean {
  const roles = user?.[ROLES_CLAIM];
  return Array.isArray(roles) && roles.includes(role);
}

/**
 * Lets only admins open the admin pages; anyone else goes back to the home page.
 * Use after authGuardFn. The gateway still checks the ADMIN role on every admin API call.
 */
export const adminGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);

  return auth.user$.pipe(
    take(1),
    map((user) => (hasRole(user, 'ADMIN') ? true : router.createUrlTree(['/']))),
  );
};
