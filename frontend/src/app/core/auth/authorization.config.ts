export const ROLES_CLAIM = 'https://mancave-barberhub/roles';
export const USER_ROLES = ['CUSTOMER', 'BARBER', 'ADMIN'] as const;
export type UserRole = (typeof USER_ROLES)[number];
export type PageAccess = 'PUBLIC' | UserRole;

export const PAGE_ACCESS: Readonly<Record<string, PageAccess>> = Object.freeze({
  '/': 'PUBLIC',
  '/services': 'PUBLIC',
  '/barbers': 'PUBLIC',
  '/about': 'PUBLIC',
  '/contact': 'PUBLIC',
  '/login': 'PUBLIC',
  '/signup': 'PUBLIC',
  '/forgot-password': 'PUBLIC',
  '/welcome': 'PUBLIC', // MCBH-16: postLoginGuard handles the redirect itself
  '/server-error': 'PUBLIC',
  '/offline': 'PUBLIC',
  '/session-expired': 'PUBLIC',
  '/access-denied': 'PUBLIC',
  '/signup/complete': 'CUSTOMER',
  '/verify-email': 'CUSTOMER',
  '/customer': 'CUSTOMER',
  '/customer/book': 'CUSTOMER',
  '/customer/book/confirmed/:appointmentId': 'CUSTOMER',
  '/barber': 'BARBER',
  '/barber/availability': 'BARBER',
  '/admin': 'ADMIN',
  '/admin/settings': 'ADMIN',
  '/admin/services': 'ADMIN',
  '/admin/employees': 'ADMIN',
  '/admin/rewards': 'ADMIN',
});

const DASHBOARDS: Record<UserRole, string> = {
  CUSTOMER: '/customer',
  BARBER: '/barber',
  ADMIN: '/admin',
};

export function accessFor(path: string): PageAccess | undefined {
  return Object.hasOwn(PAGE_ACCESS, path) ? PAGE_ACCESS[path] : undefined;
}

export function canAccess(path: string, role: UserRole | null): boolean {
  const access = accessFor(path);
  return access === 'PUBLIC' || (role !== null && access === role);
}

export function dashboardFor(role: UserRole | null): string {
  return role ? DASHBOARDS[role] : '/';
}

export function readRole(user: unknown): UserRole | null {
  if (!user || typeof user !== 'object') return null;
  const claim = (user as Record<string, unknown>)[ROLES_CLAIM];
  if (!Array.isArray(claim)) return null;
  const known = USER_ROLES.filter((role) => claim.includes(role));
  return known.length === 1 ? known[0] : null;
}

export const HEADER_LINKS = [
  { label: 'nav.home', path: '/' },
  { label: 'nav.services', path: '/services' },
  { label: 'nav.about', path: '/about' },
  { label: 'nav.contact', path: '/contact' },
  { label: 'nav.customerDashboard', path: '/customer' },
  { label: 'nav.barberDashboard', path: '/barber' },
  { label: 'nav.adminDashboard', path: '/admin' },
] as const;

export const FOOTER_LINKS = [
  { label: 'nav.services', path: '/services' },
  { label: 'nav.barbers', path: '/barbers' },
  { label: 'nav.book', path: '/customer/book' },
  { label: 'nav.login', path: '/login' },
  { label: 'nav.signup', path: '/signup' },
] as const;
