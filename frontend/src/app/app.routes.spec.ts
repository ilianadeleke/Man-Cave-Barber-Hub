import { authGuardFn } from '@auth0/auth0-angular';
import { routes } from './app.routes';
import { emailVerifiedGuard } from './core/auth/email-verified.guard';
import { accessFor } from './core/auth/authorization.config';
import { roleGuard } from './core/auth/role.guard';

describe('routes', () => {
  const route = (path: string) => routes.find((r) => r.path === path)!;

  it('lets only logged-in customers with a verified email open the booking page', () => {
    expect(route('book').canActivate).toEqual([authGuardFn, roleGuard, emailVerifiedGuard]);
  });

  it('protects customer account pages and each role dashboard', () => {
    for (const path of ['signup/complete', 'verify-email', 'customer', 'barber', 'admin']) {
      expect(route(path).canActivate).toEqual([authGuardFn, roleGuard]);
    }
  });

  it('keeps the sign-up page public', () => {
    expect(route('signup').canActivate).toBeUndefined();
  });

  it('requires a policy for every registered page and guards every restricted one', () => {
    for (const item of routes.filter((r) => r.path !== '**')) {
      const policy = accessFor('/' + item.path);
      expect(policy).toBeDefined();
      if (policy !== 'PUBLIC') expect(item.canActivate).toContain(roleGuard);
    }
  });
});
