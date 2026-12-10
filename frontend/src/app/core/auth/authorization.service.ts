import { Injectable, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { AuthService } from '@auth0/auth0-angular';
import { combineLatest, map, shareReplay } from 'rxjs';
import { UserRole, canAccess, readRole } from './authorization.config';

interface AuthorizationState {
  loading: boolean;
  authenticated: boolean;
  role: UserRole | null;
  name: string;
}

@Injectable({ providedIn: 'root' })
export class AuthorizationService {
  private readonly auth = inject(AuthService);

  readonly state$ = combineLatest({
    loading: this.auth.isLoading$,
    authenticated: this.auth.isAuthenticated$,
    user: this.auth.user$,
  }).pipe(
    map(({ loading, authenticated, user }): AuthorizationState => ({
      loading,
      authenticated: !loading && authenticated,
      role: !loading && authenticated ? readRole(user) : null,
      name: !loading && authenticated ? (user?.name ?? '') : '',
    })),
    shareReplay({ bufferSize: 1, refCount: true }),
  );

  readonly state = toSignal(this.state$, {
    initialValue: { loading: true, authenticated: false, role: null, name: '' },
  });

  allows(path: string): boolean {
    return canAccess(path, this.state().role);
  }
}
