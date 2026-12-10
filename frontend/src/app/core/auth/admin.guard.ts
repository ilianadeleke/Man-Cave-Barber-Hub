import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { map, take } from 'rxjs';

export const ROLES_CLAIM = 'https://mancave-barberhub/roles';

export const adminGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);

  return auth.user$.pipe(
    take(1),
    map((user) => {
      const roles: unknown = user?.[ROLES_CLAIM];
      return Array.isArray(roles) && roles.includes('ADMIN') ? true : router.createUrlTree(['/']);
    }),
  );
};
