import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { provideTranslateService } from '@ngx-translate/core';
import { of, throwError } from 'rxjs';
import { AccountService } from '../../../core/auth/account.service';
import { LanguageService } from '../../../core/i18n/language.service';
import { SignupPage } from './signup-page';

// No translations are loaded in tests, so the page shows the translation keys themselves.
describe('SignupPage', () => {
  let fixture: ComponentFixture<SignupPage>;
  let page: HTMLElement;
  let accountService: { signUp: ReturnType<typeof vi.fn> };
  let auth: { loginWithRedirect: ReturnType<typeof vi.fn> };

  const validForm = {
    firstName: 'Alex',
    lastName: 'Martin',
    email: 'alex.martin@email.com',
    phoneNumber: '514-555-0123',
    password: 'S3cure-pass!',
  };

  beforeEach(async () => {
    localStorage.clear();
    accountService = { signUp: vi.fn() };
    auth = { loginWithRedirect: vi.fn(() => of(undefined)) };

    await TestBed.configureTestingModule({
      imports: [SignupPage],
      providers: [
        provideRouter([]),
        provideTranslateService(),
        { provide: AccountService, useValue: accountService },
        { provide: AuthService, useValue: auth },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(SignupPage);
    page = fixture.nativeElement;
    await fixture.whenStable();
  });

  async function submit(values: Partial<typeof validForm> = validForm) {
    fixture.componentInstance.form.patchValue(values);
    page.querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
  }

  function httpError(status: number, fieldErrors: Record<string, string> = {}) {
    return throwError(() => new HttpErrorResponse({ status, error: { fieldErrors } }));
  }

  it('shows the fields of the design', () => {
    for (const id of ['first-name', 'last-name', 'email', 'phone', 'password']) {
      expect(page.querySelector(`#signup-${id}`)).not.toBeNull();
    }
    expect(page.textContent).toContain('auth.signup.title');
    expect(page.textContent).not.toContain('auth.signup.barberNote');
  });

  it('shows what is missing and does not call the API when the form is empty', async () => {
    await submit({});

    expect(accountService.signUp).not.toHaveBeenCalled();
    expect(page.querySelectorAll('.field-error').length).toBe(5);
    expect(page.textContent).toContain('validation.required');
  });

  it('sends the form in the page language, then shows "check your inbox"', async () => {
    TestBed.inject(LanguageService).current.set('fr');
    accountService.signUp.mockReturnValue(
      of({ email: 'alex.martin@email.com', emailVerified: false }),
    );

    await submit();

    expect(accountService.signUp).toHaveBeenCalledWith({ ...validForm, preferredLanguage: 'FR' });
    expect(page.textContent).toContain('auth.signup.successTitle');
    expect(page.querySelector('form')).toBeNull();
  });

  it('shows a message and a link to log in when the email is already used', async () => {
    accountService.signUp.mockReturnValue(
      httpError(409, { email: 'An account already uses this email address.' }),
    );

    await submit();

    const error = page.querySelector('#signup-email-error')!;
    expect(error.textContent).toContain('auth.signup.emailTaken');
    const loginLink = error.querySelector('a')!;
    expect(loginLink.getAttribute('href')).toBe('/login?email=alex.martin@email.com');
  });

  it('shows a message under the phone when the phone is already used', async () => {
    accountService.signUp.mockReturnValue(httpError(409, { phoneNumber: 'used' }));

    await submit();

    expect(page.querySelector('#signup-phone-error')!.textContent).toContain(
      'auth.signup.phoneTaken',
    );
  });

  it('refuses a password without a capital letter and a number, like the Auth0 policy', async () => {
    await submit({ ...validForm, password: 'lowercase-only' });

    expect(accountService.signUp).not.toHaveBeenCalled();
    expect(page.querySelector('#signup-password-error')!.textContent).toContain(
      'validation.password',
    );
  });

  it('shows the backend message under the password when Auth0 refuses it', async () => {
    accountService.signUp.mockReturnValue(
      httpError(422, { password: 'Ce mot de passe est trop faible.' }),
    );

    await submit();

    expect(page.querySelector('#signup-password-error')!.textContent).toContain(
      'Ce mot de passe est trop faible.',
    );
  });

  it('shows a general message when the servers cannot be reached', async () => {
    accountService.signUp.mockReturnValue(httpError(503));

    await submit();

    expect(page.querySelector('.form-error')!.textContent).toContain('auth.errors.unavailable');
  });

  it('starts a Google sign-up through Auth0', async () => {
    (page.querySelector('button.google') as HTMLButtonElement).click();

    expect(auth.loginWithRedirect).toHaveBeenCalledWith({
      appState: { target: '/signup/complete' },
      authorizationParams: { connection: 'google-oauth2', screen_hint: 'signup', ui_locales: 'en' },
    });
  });
});
