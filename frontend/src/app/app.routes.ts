import { Routes } from '@angular/router';
import { HomePage } from './features/home/home-page/home-page';
import { ServicesPage } from './features/services/services-page/services-page';
import { BarbersPage } from './features/barbers/barbers-page/barbers-page';
import { AboutPage } from './features/about/about-page/about-page';
import { ContactPage } from './features/contact/contact-page/contact-page';
import { LoginPage } from './features/auth/login-page/login-page';
import { emailVerifiedGuard } from './core/auth/email-verified.guard';
import { withPageAccess } from './core/auth/role.guard';
import { postLoginGuard } from './core/auth/post-login.guard';
import { AccessDeniedPage } from './features/system/access-denied-page/access-denied-page';
import { NotFoundPage } from './features/system/not-found-page/not-found-page';
import { OfflinePage } from './features/system/offline-page/offline-page';
import { ServerErrorPage } from './features/system/server-error-page/server-error-page';
import { SessionExpiredPage } from './features/system/session-expired-page/session-expired-page';

const pages: Routes = [
  { path: '', component: HomePage, title: 'titles.home' },
  { path: 'services', component: ServicesPage, title: 'titles.services' },
  { path: 'barbers', component: BarbersPage, title: 'titles.barbers' },
  { path: 'about', component: AboutPage, title: 'titles.about' },
  { path: 'contact', component: ContactPage, title: 'titles.contact' },
  { path: 'welcome', canActivate: [postLoginGuard], children: [] },
  { path: 'login', component: LoginPage, title: 'titles.login' },
  { path: 'server-error', component: ServerErrorPage, title: 'titles.serverError' },
  { path: 'offline', component: OfflinePage, title: 'titles.offline' },
  { path: 'session-expired', component: SessionExpiredPage, title: 'titles.sessionExpired' },
  { path: 'access-denied', component: AccessDeniedPage, title: 'titles.accessDenied' },
  {
    path: 'admin',
    loadComponent: () =>
      import('./features/admin/admin-layout/admin-layout').then((m) => m.AdminLayout),
    // Admin routes are protected by withPageAccess.
    children: [
      {
        path: '',
        loadComponent: () =>
          import('./features/admin/admin-dashboard').then((m) => m.AdminDashboard),
        title: 'titles.admin',
      },
      {
        path: 'settings',
        loadComponent: () =>
          import('./features/admin/settings/settings-page').then((m) => m.SettingsPage),
        title: 'titles.settings',
      },
      {
        path: 'services',
        loadComponent: () =>
          import('./features/admin/manage-services-page/manage-services-page').then(
            (m) => m.ManageServicesPage,
          ),
        title: 'titles.adminServices',
      },
      {
        path: 'employees',
        loadComponent: () =>
          import('./features/employees/employee-management/employee-management').then(
            (m) => m.EmployeeManagement,
          ),
        title: 'titles.employees',
      },
      {
        path: 'rewards',
        loadComponent: () =>
          import('./features/admin/rewards-page/rewards-page').then((m) => m.RewardsPage),
        title: 'titles.adminRewards',
      },
      {
        path: 'invoices',
        loadComponent: () =>
          import('./features/admin/invoices-page/invoices-page').then((m) => m.InvoicesPage),
        title: 'titles.adminInvoices',
      },
    ],
  },
  {
    path: 'signup',
    loadComponent: () =>
      import('./features/auth/signup-page/signup-page').then((m) => m.SignupPage),
    title: 'titles.signup',
  },
  {
    path: 'forgot-password',
    loadComponent: () =>
      import('./features/auth/forgot-password-page/forgot-password-page').then(
        (m) => m.ForgotPasswordPage,
      ),
    title: 'titles.forgotPassword',
  },
  {
    path: 'signup/complete',
    loadComponent: () =>
      import('./features/auth/complete-profile-page/complete-profile-page').then(
        (m) => m.CompleteProfilePage,
      ),
    title: 'titles.completeProfile',
  },
  {
    path: 'verify-email',
    loadComponent: () =>
      import('./features/auth/verify-email-page/verify-email-page').then((m) => m.VerifyEmailPage),
    title: 'titles.verifyEmail',
  },
  {
    path: 'customer',
    loadComponent: () =>
      import('./features/customer/customer-layout/customer-layout').then((m) => m.CustomerLayout),
    children: [
      {
        path: '',
        loadComponent: () =>
          import('./features/customer/customer-dashboard').then((m) => m.CustomerDashboard),
        title: 'titles.customerDashboard',
      },
      {
        path: 'book',
        loadComponent: () =>
          import('./features/booking/booking-page/booking-page').then((m) => m.BookingPage),
        title: 'titles.book',
        canActivate: [emailVerifiedGuard],
      },
      {
        path: 'book/confirmed/:appointmentId',
        loadComponent: () =>
          import('./features/booking/booking-confirmation/booking-confirmation').then(
            (m) => m.BookingConfirmation,
          ),
        title: 'titles.bookingConfirmed',
      },
    ],
  },
  {
    path: 'barber',
    loadComponent: () =>
      import('./features/barber/barber-layout/barber-layout').then((m) => m.BarberLayout),
    children: [
      {
        path: '',
        loadComponent: () =>
          import('./features/barber/barber-dashboard').then((m) => m.BarberDashboard),
        title: 'titles.barberDashboard',
      },
      {
        path: 'availability',
        loadComponent: () =>
          import('./features/barber/availability/my-availability-page/my-availability-page').then(
            (m) => m.MyAvailabilityPage,
          ),
        title: 'titles.myAvailability',
      },
    ],
  },
];

export const routes: Routes = [
  ...pages.map(withPageAccess),
  { path: '**', component: NotFoundPage, title: 'titles.notFound' },
];
