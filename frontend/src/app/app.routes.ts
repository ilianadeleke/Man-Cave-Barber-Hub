import { Routes } from '@angular/router';
import { HomePage } from './features/home/home-page/home-page';
import { ServicesPage } from './features/services/services-page/services-page';
import { BarbersPage } from './features/barbers/barbers-page/barbers-page';
import { AboutPage } from './features/about/about-page/about-page';
import { ContactPage } from './features/contact/contact-page/contact-page';
import { BookingPage } from './features/booking/booking-page/booking-page';
import { LoginPage } from './features/auth/login-page/login-page';

export const routes: Routes = [
  { path: '', component: HomePage, title: 'titles.home' },
  { path: 'services', component: ServicesPage, title: 'titles.services' },
  { path: 'barbers', component: BarbersPage, title: 'titles.barbers' },
  { path: 'about', component: AboutPage, title: 'titles.about' },
  { path: 'contact', component: ContactPage, title: 'titles.contact' },
  { path: 'book', component: BookingPage, title: 'titles.book' },
  { path: 'login', component: LoginPage, title: 'titles.login' },
  {
    path: 'admin',
    loadComponent: () => import('./features/admin/admin-dashboard').then((m) => m.AdminDashboard),
    title: 'titles.admin',
  },
  { path: '**', redirectTo: '' },
];
