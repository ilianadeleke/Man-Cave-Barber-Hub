import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { provideTranslateService } from '@ngx-translate/core';
import { ROLES_CLAIM, UserRole } from '../../../core/auth/authorization.config';
import { mockAuthorizationUser } from '../../../core/auth/authorization-test-support';
import { ErrorPageService } from '../../../core/errors/error-pages';
import { AccessDeniedPage } from './access-denied-page';

describe('AccessDeniedPage', () => {
  async function render(
    role: UserRole | null,
    requiredRole: UserRole | null,
    options: { noRole?: boolean } = {},
  ): Promise<HTMLElement> {
    const auth = mockAuthorizationUser(options.noRole ? 'CUSTOMER' : role);
    if (options.noRole) auth.user$.next({ name: 'Alex', [ROLES_CLAIM]: [] });
    TestBed.configureTestingModule({
      imports: [AccessDeniedPage],
      providers: [
        provideRouter([]),
        provideTranslateService(),
        { provide: AuthService, useValue: auth },
        {
          provide: ErrorPageService,
          useValue: { context: signal({ returnUrl: '/admin', requiredRole }) },
        },
      ],
    });
    const fixture = TestBed.createComponent(AccessDeniedPage);
    await fixture.whenStable();
    return fixture.nativeElement;
  }

  const links = (page: HTMLElement) =>
    Array.from(page.querySelectorAll('.actions a')).map((a) => [
      a.textContent.trim(),
      a.getAttribute('href'),
    ]);

  it('tells a barber the admin page is for the admin and sends them to their schedule', async () => {
    const page = await render('BARBER', 'ADMIN');

    expect(page.querySelector('.code')?.textContent).toContain('403');
    expect(page.querySelector('h1')?.textContent).toContain('system.accessDenied.title.ADMIN');
    expect(page.textContent).toContain('system.accessDenied.message.barberOnAdminPage');
    expect(links(page)).toEqual([
      ['system.accessDenied.toDashboard.BARBER', '/barber'],
      ['system.backHome', '/'],
    ]);
  });

  it('sends a customer back to their own dashboard', async () => {
    const page = await render('CUSTOMER', 'ADMIN');

    expect(page.textContent).toContain('system.accessDenied.message.CUSTOMER');
    expect(links(page)[0]).toEqual(['system.accessDenied.toDashboard.CUSTOMER', '/customer']);
  });

  it('uses a generic title for a 403 from the API', async () => {
    const page = await render('ADMIN', null);

    expect(page.querySelector('h1')?.textContent).toContain('system.accessDenied.title.generic');
    expect(page.textContent).toContain('system.accessDenied.message.ADMIN');
  });

  it('offers Home and Log in to a guest', async () => {
    const page = await render(null, 'ADMIN');

    expect(page.textContent).toContain('system.accessDenied.message.guest');
    expect(links(page)).toEqual([
      ['system.backHome', '/'],
      ['nav.login', '/login'],
    ]);
  });

  it('offers only Home to a logged-in user without a role', async () => {
    const page = await render(null, 'ADMIN', { noRole: true });

    expect(page.textContent).toContain('system.accessDenied.message.noRole');
    expect(links(page)).toEqual([['system.backHome', '/']]);
  });
});
