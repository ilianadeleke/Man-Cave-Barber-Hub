import { authGuardFn } from '@auth0/auth0-angular';
import { Routes } from '@angular/router';
import { routes } from './app.routes';
import { emailVerifiedGuard } from './core/auth/email-verified.guard';
import { accessFor, canAccess } from './core/auth/authorization.config';
import { roleGuard } from './core/auth/role.guard';
import { NotFoundPage } from './features/system/not-found-page/not-found-page';

describe('routes', () => {
  const route = (path: string) => routes.find((r) => r.path === path)!;

  it('lets only logged-in customers with a verified email open the booking page', () => {
    const book = route('customer').children?.find((child) => child.path === 'book');
    expect(book?.canActivate).toEqual([authGuardFn, roleGuard, emailVerifiedGuard]);
  });

  it('lets only logged-in customers open the booking confirmation page', () => {
    const confirmed = route('customer').children?.find(
      (child) => child.path === 'book/confirmed/:appointmentId',
    );
    expect(confirmed?.canActivate).toEqual([authGuardFn, roleGuard]);
  });

  it('no longer has the old /book route (it moved to /customer/book in CUST-04)', () => {
    expect(routes.some((r) => r.path === 'book')).toBe(false);
  });

  it('protects customer account pages and each role dashboard', () => {
    for (const path of ['signup/complete', 'verify-email', 'customer', 'barber', 'admin']) {
      expect(route(path).canActivate).toEqual([authGuardFn, roleGuard]);
    }
  });

  it('keeps the sign-up page public', () => {
    expect(route('signup').canActivate).toBeUndefined();
  });

  it('keeps the forgot password page public, so a blocked user can open it', () => {
    expect(route('forgot-password').canActivate).toBeUndefined();
    expect(canAccess('/forgot-password', null)).toBe(true);
  });

  it('requires a policy for every registered page and guards every restricted one', () => {
    function verifyRoutes(items: Routes, parent = '') {
      for (const item of items) {
        if (item.path === '**') continue;

        const path = `/${[parent, item.path].filter(Boolean).join('/').split('/').filter(Boolean).join('/')}`;

        const policy = accessFor(path);

        expect(policy).toBeDefined();

        if (policy !== 'PUBLIC') {
          expect(item.canActivate).toContain(authGuardFn);
          expect(item.canActivate).toContain(roleGuard);
        }

        if (item.children) {
          verifyRoutes(item.children, path);
        }
      }
    }

    verifyRoutes(routes);
  });

  it('lets only logged-in barbers open the My Availability page', () => {
    const availability = route('barber').children!.find((child) => child.path === 'availability');

    expect(availability?.canActivate).toEqual([authGuardFn, roleGuard]);
    expect(canAccess('/barber/availability', 'BARBER')).toBe(true);
    expect(canAccess('/barber/availability', 'ADMIN')).toBe(false);
    expect(canAccess('/barber/availability', 'CUSTOMER')).toBe(false);
    expect(canAccess('/barber/availability', null)).toBe(false);
  });

  it('lets only logged-in admins open the services and pricing page', () => {
    const services = route('admin').children!.find((child) => child.path === 'services');

    expect(services?.canActivate).toEqual([authGuardFn, roleGuard]);
    expect(canAccess('/admin/services', 'ADMIN')).toBe(true);
    expect(canAccess('/admin/services', 'CUSTOMER')).toBe(false);
    expect(canAccess('/admin/services', 'BARBER')).toBe(false);
    expect(canAccess('/admin/services', null)).toBe(false);
  });

  it('has the admin dashboard, settings, services, employees, rewards and invoices pages', () => {
    expect(route('admin').children!.map((child) => child.path)).toEqual([
      '',
      'settings',
      'services',
      'employees',
      'rewards',
      'invoices',
    ]);
  });

  it('restricts the admin rewards page to administrators', () => {
    expect(canAccess('/admin/rewards', 'ADMIN')).toBe(true);
    expect(canAccess('/admin/rewards', 'CUSTOMER')).toBe(false);
    expect(canAccess('/admin/rewards', 'BARBER')).toBe(false);
  });

  it('restricts the admin invoices page to administrators', () => {
    expect(canAccess('/admin/invoices', 'ADMIN')).toBe(true);
    expect(canAccess('/admin/invoices', 'CUSTOMER')).toBe(false);
    expect(canAccess('/admin/invoices', 'BARBER')).toBe(false);
    expect(canAccess('/admin/invoices', null)).toBe(false);
  });

  it('restricts the admin settings page to administrators', () => {
    expect(canAccess('/admin/settings', 'ADMIN')).toBe(true);
    expect(canAccess('/admin/settings', 'CUSTOMER')).toBe(false);
    expect(canAccess('/admin/settings', 'BARBER')).toBe(false);
    expect(canAccess('/admin/settings', null)).toBe(false);
  });

  it('protects the admin settings child route', () => {
    const settings = route('admin').children!.find((child) => child.path === 'settings');

    expect(settings?.canActivate).toEqual([authGuardFn, roleGuard]);
  });

  it('protects the employee management child route', () => {
    const employees = route('admin').children!.find((child) => child.path === 'employees');
    expect(employees?.canActivate).toContain(authGuardFn);
    expect(employees?.canActivate).toContain(roleGuard);
  });

  it('shows the Page not found page for unknown URLs instead of redirecting home', () => {
    const fallback = routes[routes.length - 1];
    expect(fallback.path).toBe('**');
    expect(fallback.component).toBe(NotFoundPage);
    expect(fallback.redirectTo).toBeUndefined();
  });

  it('keeps the system pages public and loaded up front, so they open while offline', () => {
    for (const path of ['server-error', 'offline', 'session-expired', 'access-denied']) {
      expect(route(path).canActivate).toBeUndefined();
      expect(route(path).component).toBeDefined();
      expect(route(path).loadComponent).toBeUndefined();
      expect(canAccess(`/${path}`, null)).toBe(true);
    }
  });
});
