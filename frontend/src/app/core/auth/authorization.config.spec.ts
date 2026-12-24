import { canAccess, dashboardFor, readRole, ROLES_CLAIM, USER_ROLES } from './authorization.config';

describe('centralized authorization policy', () => {
  it('keeps public pages public for all roles and guests', () => {
    for (const role of [null, ...USER_ROLES]) {
      for (const path of [
        '/',
        '/services',
        '/barbers',
        '/about',
        '/contact',
        '/login',
        '/signup',
        '/forgot-password',
      ]) {
        expect(canAccess(path, role)).toBe(true);
      }
    }
  });

  it('restricts protected pages to the exact role', () => {
    for (const role of [null, ...USER_ROLES]) {
      expect(canAccess('/admin', role)).toBe(role === 'ADMIN');
      expect(canAccess('/admin/employees', role)).toBe(role === 'ADMIN');
      expect(canAccess('/customer', role)).toBe(role === 'CUSTOMER');
      expect(canAccess('/customer/book', role)).toBe(role === 'CUSTOMER');
      expect(canAccess('/customer/book/confirmed/:appointmentId', role)).toBe(role === 'CUSTOMER');
      expect(canAccess('/signup/complete', role)).toBe(role === 'CUSTOMER');
      expect(canAccess('/verify-email', role)).toBe(role === 'CUSTOMER');
      expect(canAccess('/barber', role)).toBe(role === 'BARBER');
      expect(canAccess('/unknown', role)).toBe(false);
    }
  });

  it('resolves dashboard destinations', () => {
    expect(dashboardFor('CUSTOMER')).toBe('/customer');
    expect(dashboardFor('BARBER')).toBe('/barber');
    expect(dashboardFor('ADMIN')).toBe('/admin');
    expect(dashboardFor(null)).toBe('/');
  });

  it('reads only recognized Auth0 role claims', () => {
    for (const role of USER_ROLES) expect(readRole({ [ROLES_CLAIM]: [role] })).toBe(role);
    for (const user of [
      null,
      {},
      { [ROLES_CLAIM]: 'ADMIN' },
      { [ROLES_CLAIM]: ['OWNER'] },
      { [ROLES_CLAIM]: ['CUSTOMER', 'BARBER'] },
    ])
      expect(readRole(user)).toBeNull();
  });
});
