import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { Subject, of, throwError } from 'rxjs';
import { PasswordResetService } from '../../../core/auth/password-reset.service';
import { ForgotPasswordPage } from './forgot-password-page';

describe('ForgotPasswordPage', () => {
  let fixture: ComponentFixture<ForgotPasswordPage>;
  let page: HTMLElement;
  let passwordReset: { sendResetEmail: ReturnType<typeof vi.fn> };

  async function create(queryParams: Record<string, string> = {}) {
    passwordReset = { sendResetEmail: vi.fn() };
    await TestBed.configureTestingModule({
      imports: [ForgotPasswordPage],
      providers: [
        provideRouter([]),
        provideTranslateService(),
        { provide: PasswordResetService, useValue: passwordReset },
        {
          provide: ActivatedRoute,
          useValue: { snapshot: { queryParamMap: convertToParamMap(queryParams) } },
        },
      ],
    }).compileComponents();
    fixture = TestBed.createComponent(ForgotPasswordPage);
    page = fixture.nativeElement;
    await fixture.whenStable();
  }

  async function submit(email?: string) {
    if (email !== undefined) fixture.componentInstance.form.patchValue({ email });
    page.querySelector('form')!.dispatchEvent(new Event('submit'));
    await fixture.whenStable();
  }

  it('shows the email field and a link back to log in', async () => {
    await create();
    expect(page.querySelector('#forgot-password-email')).not.toBeNull();
    expect(page.textContent).toContain('auth.forgotPassword.title');
    expect(page.querySelector('a[href="/login"]')).not.toBeNull();
  });

  it('pre-fills the email that comes from the login page', async () => {
    await create({ email: 'alex.martin@email.com' });
    expect(fixture.componentInstance.form.controls.email.value).toBe('alex.martin@email.com');
  });

  it('does not call Auth0 when the email is empty or not valid', async () => {
    await create();
    await submit('');
    expect(page.querySelector('#forgot-password-email-error')!.textContent).toContain(
      'validation.required',
    );

    await submit('alex@email');
    expect(page.querySelector('#forgot-password-email-error')!.textContent).toContain(
      'validation.email',
    );
    expect(passwordReset.sendResetEmail).not.toHaveBeenCalled();
  });

  it('sends the reset email, then says the link is valid for 1 hour', async () => {
    await create();
    passwordReset.sendResetEmail.mockReturnValue(of(undefined));

    await submit(' alex.martin@email.com ');

    expect(passwordReset.sendResetEmail).toHaveBeenCalledWith('alex.martin@email.com');
    expect(page.querySelector('[role="status"]')!.textContent).toContain(
      'auth.forgotPassword.sentTitle',
    );
    expect(page.textContent).toContain('auth.forgotPassword.expiresTitle');
    expect(page.querySelector('form')).toBeNull();
    expect(page.querySelector('a.btn')!.getAttribute('href')).toBe(
      '/login?email=alex.martin@email.com',
    );
  });

  it('disables the button while the request is running', async () => {
    await create();
    const pending = new Subject<void>();
    passwordReset.sendResetEmail.mockReturnValue(pending);

    await submit('alex.martin@email.com');

    const button = page.querySelector('button[type="submit"]') as HTMLButtonElement;
    expect(button.disabled).toBe(true);
    expect(button.textContent).toContain('auth.forgotPassword.submitting');

    pending.next();
    pending.complete();
    await fixture.whenStable();
    expect(page.querySelector('form')).toBeNull();
  });

  it('shows a general message when Auth0 refuses the request', async () => {
    await create();
    passwordReset.sendResetEmail.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 429 })),
    );

    await submit('alex.martin@email.com');

    expect(page.querySelector('[role="alert"]')!.textContent).toContain('auth.errors.generic');
    expect(page.querySelector('form')).not.toBeNull();
  });

  it('says the servers cannot be reached when the request does not get through', async () => {
    await create();
    passwordReset.sendResetEmail.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 0 })),
    );

    await submit('alex.martin@email.com');

    expect(page.querySelector('[role="alert"]')!.textContent).toContain('auth.errors.unavailable');
  });
});
