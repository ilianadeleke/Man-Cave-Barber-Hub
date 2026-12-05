import { Routes } from '@angular/router';
import { HomePage } from './features/home/home-page/home-page';
import { ServicesPage } from './features/services/services-page/services-page';
import { BarbersPage } from './features/barbers/barbers-page/barbers-page';
import { AboutPage } from './features/about/about-page/about-page';
import { ContactPage } from './features/contact/contact-page/contact-page';
import { BookingPage } from './features/booking/booking-page/booking-page';
import { LoginPage } from './features/auth/login-page/login-page';

export const routes: Routes = [
  { path: '', component: HomePage, title: 'Man Cave Barber Hub' },
  { path: 'services', component: ServicesPage, title: 'Services' },
  { path: 'barbers', component: BarbersPage, title: 'Barbers' },
  { path: 'about', component: AboutPage, title: 'About us' },
  { path: 'contact', component: ContactPage, title: 'Contact us' },
  { path: 'book', component: BookingPage, title: 'Book now' },
  { path: 'login', component: LoginPage, title: 'Log in' },
  { path: '**', redirectTo: '' },
];
