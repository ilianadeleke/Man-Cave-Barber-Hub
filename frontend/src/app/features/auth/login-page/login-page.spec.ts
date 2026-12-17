import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { provideTranslateService } from '@ngx-translate/core';
import { Subject, of } from 'rxjs';
import { LoginPage } from './login-page';

describe('LoginPage', () => {
  let fixture: ComponentFixture<LoginPage>;
  let page: HTMLElement;
  let auth: { loginWithRedirect: ReturnType<typeof vi.fn>; error$: Subject<Error> };

  async function create(queryParams: Record<string, string> = {}) {
    localStorage.clear();
    auth = { loginWithRedirect: vi.fn(() => of(undefined)), error$: new Subject<Error>() };
    await TestBed.configureTestingModule({
      imports: [LoginPage],
      providers: [
        provideRouter([]),
        provideTranslateService(),
        { provide: AuthService, useValue: auth },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { queryParamMap: convertToParamMap(queryParams) } },
        },
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(LoginPage);
    page = fixture.nativeElement;
    await fixture.whenStable();
  }

  function button(text: string): HTMLButtonElement {
    return [...page.querySelectorAll('button')].find((b) => b.textContent.includes(text))!;
  }

  it('logs in with email and password on Auth0, in the current language', async () => {
    await create();
    button('auth.login.submit').click();
    expect(auth.loginWithRedirect).toHaveBeenCalledWith({
      appState: { target: '/welcome' },
      authorizationParams: { ui_locales: 'en' },
    });
  });

  it('pre-fills the email that comes from the signup page', async () => {
    await create({ email: 'alex@email.com' });
    button('auth.login.submit').click();
    expect(auth.loginWithRedirect.mock.calls[0][0].authorizationParams.login_hint).toBe(
      'alex@email.com',
    );
  });

  it('logs in with Google', async () => {
    await create();
    button('auth.signup.google').click();
    expect(auth.loginWithRedirect.mock.calls[0][0].authorizationParams.connection).toBe(
      'google-oauth2',
    );
  });

  it('links to sign-up without displaying the internal role note', async () => {
    await create();
    expect(page.querySelector('a[href="/signup"]')).not.toBeNull();
    expect(page.textContent).not.toContain('auth.login.roleNote');
  });

  it('links to the forgot password page', async () => {
    await create();
    expect(page.querySelector('a.forgot')?.getAttribute('href')).toBe('/forgot-password');
    expect(page.querySelector('a.forgot')?.textContent).toContain('auth.login.forgotPassword');
  });

  it('passes the email from the signup page to the forgot password page', async () => {
    await create({ email: 'alex@email.com' });
    expect(page.querySelector('a.forgot')?.getAttribute('href')).toBe(
      '/forgot-password?email=alex@email.com',
    );
  });

  it('shows one generic message when Auth0 returns an error', async () => {
    await create();
    expect(page.querySelector('[role="alert"]')).toBeNull();
    auth.error$.next(new Error('access_denied'));
    await fixture.whenStable();
    expect(page.querySelector('[role="alert"]')?.textContent).toContain('auth.login.failed');
  });
});
