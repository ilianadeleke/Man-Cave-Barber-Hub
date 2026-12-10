import { authGuardFn } from '@auth0/auth0-angular';
import { routes } from './app.routes';
import { emailVerifiedGuard } from './core/auth/email-verified.guard';
import { adminGuard } from './core/auth/admin.guard';

describe('routes', () => {
  const route = (path: string) => routes.find((r) => r.path === path)!;

  it('lets only logged-in customers with a verified email open the booking page', () => {
    expect(route('book').canActivate).toEqual([authGuardFn, emailVerifiedGuard]);
  });

  it('needs a login for the profile completion and email verification pages', () => {
    expect(route('signup/complete').canActivate).toEqual([authGuardFn]);
    expect(route('verify-email').canActivate).toEqual([authGuardFn]);
  });

  it('keeps the sign-up page public', () => {
    expect(route('signup').canActivate).toBeUndefined();
  });

  it('lets only logged-in admins open the services and pricing page', () => {
    expect(route('admin/services').canActivate).toEqual([authGuardFn, adminGuard]);
  });

  it('has the admin dashboard and settings pages', () => {
    expect(route('admin').children!.map((child) => child.path)).toEqual(['', 'settings']);
  });
});
