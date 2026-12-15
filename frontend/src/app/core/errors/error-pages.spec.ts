import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { RedirectCommand, Router, provideRouter } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { of } from 'rxjs';
import { mockAuthorizationUser } from '../auth/authorization-test-support';
import { ErrorPageService } from './error-pages';

@Component({ template: '' })
class TestPage {}

describe('ErrorPageService', () => {
  let service: ErrorPageService;
  let router: Router;
  let logout: ReturnType<typeof vi.fn>;

  beforeEach(async () => {
    logout = vi.fn(() => of(undefined));
    TestBed.configureTestingModule({
      providers: [
        provideRouter([
          { path: '', component: TestPage },
          { path: 'admin/services', component: TestPage },
          { path: 'server-error', component: TestPage },
          { path: 'offline', component: TestPage },
          { path: 'session-expired', component: TestPage },
          { path: 'access-denied', component: TestPage },
        ]),
        { provide: AuthService, useValue: { ...mockAuthorizationUser('ADMIN'), logout } },
      ],
    });
    service = TestBed.inject(ErrorPageService);
    router = TestBed.inject(Router);
    await router.navigateByUrl('/admin/services?tab=1');
  });

  it('opens the page without changing the address bar and remembers where the user was', async () => {
    const navigate = vi.spyOn(router, 'navigateByUrl');

    service.open('serverError');
    await vi.waitFor(() => expect(router.url).toBe('/server-error'));

    expect(navigate).toHaveBeenCalledWith('/server-error', { skipLocationChange: true });
    expect(service.context()).toEqual({
      returnUrl: '/admin/services?tab=1',
      requiredRole: null,
      status: null,
      requestId: null,
    });
  });

  it('remembers the status and request ID of the failed call', () => {
    service.open('serverError', { status: 503, requestId: 'abc-123' });

    expect(service.context()).toEqual(
      expect.objectContaining({ status: 503, requestId: 'abc-123' }),
    );
  });

  it('does not open the same page twice', async () => {
    service.open('offline');
    await vi.waitFor(() => expect(router.url).toBe('/offline'));
    const navigate = vi.spyOn(router, 'navigateByUrl');

    service.open('offline');

    expect(navigate).not.toHaveBeenCalled();
  });

  it('keeps the original page when one error page replaces another', async () => {
    service.open('offline');
    await vi.waitFor(() => expect(router.url).toBe('/offline'));

    service.open('serverError');
    await vi.waitFor(() => expect(router.url).toBe('/server-error'));

    expect(service.context().returnUrl).toBe('/admin/services?tab=1');
  });

  it('clears the local Auth0 session when the session expired', () => {
    service.open('sessionExpired');
    expect(logout).toHaveBeenCalledWith({ openUrl: false });
  });

  it('does not log out for the other pages', () => {
    service.open('accessDenied');
    expect(logout).not.toHaveBeenCalled();
  });

  it('builds the guard redirect to Access denied and remembers who the page is for', () => {
    const command = service.accessDenied('/admin/employees', 'ADMIN');

    expect(command).toBeInstanceOf(RedirectCommand);
    expect(router.serializeUrl(command.redirectTo)).toBe('/access-denied');
    expect(command.navigationBehaviorOptions).toEqual({ skipLocationChange: true });
    expect(service.context()).toEqual({
      returnUrl: '/admin/employees',
      requiredRole: 'ADMIN',
      status: null,
      requestId: null,
    });
  });

  it('goes back to the remembered page on retry', async () => {
    service.open('serverError');
    await vi.waitFor(() => expect(router.url).toBe('/server-error'));

    service.retry();

    await vi.waitFor(() => expect(router.url).toBe('/admin/services?tab=1'));
  });
});
