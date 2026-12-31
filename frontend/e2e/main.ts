// Dedicated local browser-test entry point. Never used by the normal build.
import { registerLocaleData } from '@angular/common';
import {
  HttpInterceptorFn,
  HttpResponse,
  HttpErrorResponse,
  provideHttpClient,
  withInterceptors,
} from '@angular/common/http';
import localeEnCa from '@angular/common/locales/en-CA';
import localeFrCa from '@angular/common/locales/fr-CA';
import { inject, provideAppInitializer } from '@angular/core';
import { bootstrapApplication } from '@angular/platform-browser';
import { provideRouter, TitleStrategy } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { provideTranslateService } from '@ngx-translate/core';
import { provideTranslateHttpLoader } from '@ngx-translate/http-loader';
import { firstValueFrom, of, throwError } from 'rxjs';
import { App } from '../src/app/app';
import { routes } from '../src/app/app.routes';
import { ROLES_CLAIM, USER_ROLES, UserRole } from '../src/app/core/auth/authorization.config';
import { mockAuthorizationUser } from '../src/app/core/auth/authorization-test-support';
import { LanguageService } from '../src/app/core/i18n/language.service';
import { TranslatedTitleStrategy } from '../src/app/core/i18n/translated-title.strategy';

if (location.hostname !== '127.0.0.1' || location.port !== '4300') {
  throw new Error('Mock-auth browser tests may only run on 127.0.0.1:4300');
}
registerLocaleData(localeEnCa);
registerLocaleData(localeFrCa);
const requested = new URLSearchParams(location.search).get('testRole');
const role: UserRole | null = USER_ROLES.find((r) => r === requested) ?? null;
const mock = mockAuthorizationUser(role);
const missingProfile =
  role === 'CUSTOMER' && new URLSearchParams(location.search).get('testProfile') === 'missing';
const profileEmail = 'long.customer.email.for.responsive.testing@example.com';
if (role) {
  mock.user$.next({
    name: missingProfile ? profileEmail : 'Alex (test)',
    ...(missingProfile ? { email: profileEmail } : {}),
    email_verified: true,
    [ROLES_CLAIM]: [role],
  });
}
const mockAuth = {
  ...mock,
  loginWithRedirect: () => {
    location.assign('/login');
    return of(undefined);
  },
  error$: of(),
};
// No real backend or Auth0 requests from this test build. The e2e proxy is empty.
// SHOP-02 routes below are allowed only to the local server for Playwright interception.
const mockHttp: HttpInterceptorFn = (request, next) => {
  const url = new URL(request.url, location.origin);
  if (
    missingProfile &&
    url.origin === location.origin &&
    url.pathname === '/api/v1/customers/me' &&
    request.method === 'GET'
  ) {
    return throwError(() => new HttpErrorResponse({ status: 404 }));
  }
  if (
    url.origin === location.origin &&
    url.pathname === '/api/v1/backups/latest' &&
    request.method === 'GET'
  ) {
    return of(new HttpResponse({ status: 200, body: null }));
  }
  if (
    url.origin === location.origin &&
    ((request.method === 'GET' &&
      [
        '/api/v1/invoices',
        '/api/v1/invoices/shop-info',
        '/api/v1/invoices/settings',
        '/api/v1/rewards/earning-rule',
        '/api/v1/rewards/all',
        '/api/v1/services',
        '/api/v1/services/all',
        '/api/v1/invoices/tax-rates',
        '/api/v1/barbers',
        '/api/v1/barbers/active',
      ].includes(url.pathname)) ||
      (request.method === 'GET' && url.pathname.startsWith('/api/v1/invoices/appointments/')) ||
      (request.method === 'POST' && /^\/api\/v1\/invoices\/[^/]+\/resend$/.test(url.pathname)) ||
      (request.method === 'POST' && url.pathname === '/api/v1/barbers'))
  ) {
    return next(request);
  }
  if (
    url.origin === location.origin &&
    ((['PUT', 'DELETE'].includes(request.method) &&
      /^\/api\/v1\/barbers\/[^/]+(?:\/photo)?$/.test(url.pathname)) ||
      (request.method === 'GET' &&
        /^\/api\/v1\/barbers\/[^/]+\/deactivation-preview$/.test(url.pathname)))
  )
    return next(request);
  if (
    url.origin === location.origin &&
    ((url.pathname === '/api/v1/shop-hours' && ['GET', 'PUT'].includes(request.method)) ||
      (url.pathname === '/api/v1/shop-hours/closed-dates' && request.method === 'POST') ||
      (url.pathname.startsWith('/api/v1/shop-hours/closed-dates/') && request.method === 'DELETE')) ||
    (url.pathname === '/api/v1/shop-hours/cancellation-policy' &&
      ['GET', 'PUT'].includes(request.method))
  )
    return next(request);
  if (url.origin === location.origin && url.pathname.startsWith('/api/v1/barbers/me/')) {
    return next(request);
  }
  if (
    url.origin === location.origin &&
    ((request.method === 'GET' &&
      (['/api/v1/appointments/slots', '/api/v1/appointments/slots/week'].includes(url.pathname) ||
        /^\/api\/v1\/appointments\/[^/]+$/.test(url.pathname) ||
        url.pathname === '/api/v1/customers/me')) ||
      (request.method === 'POST' && url.pathname === '/api/v1/appointments'
        ||
        /^\/api\/v1\/appointments\/[^/]+\/cancel$/.test(url.pathname)))
  ) {
    return next(request);
  }
  if (
    url.origin === location.origin &&
    url.pathname.startsWith('/i18n/') &&
    request.method === 'GET'
  ) {
    return next(request);
  }
  return throwError(
    () => new HttpErrorResponse({ status: 403, statusText: 'Blocked by test harness' }),
  );
};
bootstrapApplication(App, {
  providers: [
    provideRouter(routes),
    provideHttpClient(withInterceptors([mockHttp])),
    { provide: AuthService, useValue: mockAuth },
    provideTranslateService({
      loader: provideTranslateHttpLoader({ prefix: '/i18n/', suffix: '.json' }),
      fallbackLang: 'en',
    }),
    { provide: TitleStrategy, useClass: TranslatedTitleStrategy },
    provideAppInitializer(() => firstValueFrom(inject(LanguageService).init())),
  ],
}).catch(console.error);
