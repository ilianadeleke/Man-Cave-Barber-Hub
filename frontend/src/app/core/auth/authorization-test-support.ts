import { BehaviorSubject, of } from 'rxjs';
import { ROLES_CLAIM, UserRole } from './authorization.config';

export function mockAuthorizationUser(role: UserRole | null = null) {
  return {
    isLoading$: new BehaviorSubject(false),
    isAuthenticated$: new BehaviorSubject(role !== null),
    user$: new BehaviorSubject<Record<string, unknown> | null>(
      role ? { name: 'Alex', [ROLES_CLAIM]: [role] } : null,
    ),
    logout: () => of(undefined),
  };
}
