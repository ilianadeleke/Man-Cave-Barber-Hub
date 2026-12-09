import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { map, take } from 'rxjs';


export const emailVerifiedGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const router = inject(Router);

  return auth.user$.pipe(
    take(1),
    map((user) =>
      user?.email_verified
        ? true
        : router.createUrlTree(['/verify-email'], { queryParams: { returnUrl: state.url } }),
    ),
  );
};
