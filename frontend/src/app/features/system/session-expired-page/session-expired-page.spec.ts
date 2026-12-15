import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { provideTranslateService } from '@ngx-translate/core';
import { of } from 'rxjs';
import { ErrorPageService } from '../../../core/errors/error-pages';
import { SessionExpiredPage } from './session-expired-page';

describe('SessionExpiredPage', () => {
  let loginWithRedirect: ReturnType<typeof vi.fn>;
  let page: HTMLElement;

  beforeEach(async () => {
    localStorage.clear();
    loginWithRedirect = vi.fn(() => of(undefined));
    TestBed.configureTestingModule({
      imports: [SessionExpiredPage],
      providers: [
        provideRouter([]),
        provideTranslateService(),
        { provide: AuthService, useValue: { loginWithRedirect } },
        {
          provide: ErrorPageService,
          useValue: { context: signal({ returnUrl: '/admin/services', requiredRole: null }) },
        },
      ],
    });
    const fixture = TestBed.createComponent(SessionExpiredPage);
    await fixture.whenStable();
    page = fixture.nativeElement;
  });

  it('explains that the user was logged out', () => {
    expect(page.querySelector('h1')?.textContent).toContain('system.sessionExpired.title');
    expect(page.textContent).toContain('system.sessionExpired.message');
  });

  it('logs in again and comes back to the page the user was on', () => {
    page.querySelector<HTMLButtonElement>('button.btn-primary')!.click();

    expect(loginWithRedirect).toHaveBeenCalledWith({
      appState: { target: '/admin/services' },
      authorizationParams: { ui_locales: 'en' },
    });
  });

  it('links back home', () => {
    expect(page.querySelector('a.btn-secondary')?.getAttribute('href')).toBe('/');
  });
});
