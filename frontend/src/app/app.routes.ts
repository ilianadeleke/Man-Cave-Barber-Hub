import { Routes } from '@angular/router';
import { authGuardFn } from '@auth0/auth0-angular';
import { HomePage } from './features/home/home-page/home-page';
import { ServicesPage } from './features/services/services-page/services-page';
import { BarbersPage } from './features/barbers/barbers-page/barbers-page';
import { AboutPage } from './features/about/about-page/about-page';
import { ContactPage } from './features/contact/contact-page/contact-page';
import { BookingPage } from './features/booking/booking-page/booking-page';
import { LoginPage } from './features/auth/login-page/login-page';
import { emailVerifiedGuard } from './core/auth/email-verified.guard';
import { adminGuard } from './core/auth/admin.guard';

export const routes: Routes = [
  { path: '', component: HomePage, title: 'titles.home' },
  { path: 'services', component: ServicesPage, title: 'titles.services' },
  { path: 'barbers', component: BarbersPage, title: 'titles.barbers' },
  { path: 'about', component: AboutPage, title: 'titles.about' },
  { path: 'contact', component: ContactPage, title: 'titles.contact' },
  {
    path: 'book',
    component: BookingPage,
    title: 'titles.book',
    canActivate: [authGuardFn, emailVerifiedGuard],
  },
  { path: 'login', component: LoginPage, title: 'titles.login' },
  {
    path: 'admin',
    loadComponent: () =>
      import('./features/admin/admin-layout/admin-layout').then((m) => m.AdminLayout),
    // TODO: add canActivate: [authGuardFn, adminGuard] once the login page is done.
    // Until then the admin pages are open in the browser; the gateway still checks ADMIN when security is on.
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
    ],
  },
  {
    path: 'signup',
    loadComponent: () =>
      import('./features/auth/signup-page/signup-page').then((m) => m.SignupPage),
    title: 'titles.signup',
  },
  {
    path: 'signup/complete',
    loadComponent: () =>
      import('./features/auth/complete-profile-page/complete-profile-page').then(
        (m) => m.CompleteProfilePage,
      ),
    title: 'titles.completeProfile',
    canActivate: [authGuardFn],
  },
  {
    path: 'verify-email',
    loadComponent: () =>
      import('./features/auth/verify-email-page/verify-email-page').then((m) => m.VerifyEmailPage),
    title: 'titles.verifyEmail',
    canActivate: [authGuardFn],
  },
  {
    path: 'admin/services',
    loadComponent: () =>
      import('./features/admin/manage-services-page/manage-services-page').then(
        (m) => m.ManageServicesPage,
      ),
    title: 'titles.adminServices',
    canActivate: [authGuardFn, adminGuard],
  },
  { path: '**', redirectTo: '' },
];
