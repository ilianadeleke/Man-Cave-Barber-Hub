import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, Router, convertToParamMap, provideRouter } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { provideTranslateService } from '@ngx-translate/core';
import { BehaviorSubject, of, throwError } from 'rxjs';
import { AccountService } from '../../../core/auth/account.service';
import { VerifyEmailPage } from './verify-email-page';

describe('VerifyEmailPage', () => {
  let fixture: ComponentFixture<VerifyEmailPage>;
  let page: HTMLElement;
  type TestUser = { email: string; email_verified: boolean };
  let user$: BehaviorSubject<TestUser>;
  let accountService: { resendVerificationEmail: ReturnType<typeof vi.fn> };
  let auth: { user$: BehaviorSubject<TestUser>; getAccessTokenSilently: ReturnType<typeof vi.fn> };
  let navigateByUrl: ReturnType<typeof vi.spyOn>;

  beforeEach(async () => {
    user$ = new BehaviorSubject<TestUser>({
      email: 'alex.martin@email.com',
      email_verified: false,
    });
    accountService = { resendVerificationEmail: vi.fn() };
    auth = { user$, getAccessTokenSilently: vi.fn(() => of('fresh-token')) };

    await TestBed.configureTestingModule({
      imports: [VerifyEmailPage],
      providers: [
        provideRouter([]),
        provideTranslateService(),
        { provide: AccountService, useValue: accountService },
        { provide: AuthService, useValue: auth },
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: { queryParamMap: convertToParamMap({ returnUrl: '/customer/book' }) },
          },
        },
      ],
    }).compileComponents();
    navigateByUrl = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);

    fixture = TestBed.createComponent(VerifyEmailPage);
    page = fixture.nativeElement;
    await fixture.whenStable();
  });

  function click(selector: string) {
    (page.querySelector(selector) as HTMLButtonElement).click();
    return fixture.whenStable();
  }

  it('sends the email again', async () => {
    accountService.resendVerificationEmail.mockReturnValue(of(undefined));

    await click('button.link-button');

    expect(page.textContent).toContain('auth.verifyEmail.sent');
  });

  it('gets fresh tokens and goes back to the booking once the email is verified', async () => {
    user$.next({ email: 'alex.martin@email.com', email_verified: true });

    await click('button.btn-primary');

    expect(auth.getAccessTokenSilently).toHaveBeenCalledWith({ cacheMode: 'off' });
    expect(navigateByUrl).toHaveBeenCalledWith('/customer/book');
  });

  it('says the email is not verified yet', async () => {
    await click('button.btn-primary');

    expect(navigateByUrl).not.toHaveBeenCalled();
    expect(page.textContent).toContain('auth.verifyEmail.stillUnverified');
  });

  it('checks again when the backend says the email is already verified', async () => {
    accountService.resendVerificationEmail.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 409 })),
    );
    user$.next({ email: 'alex.martin@email.com', email_verified: true });

    await click('button.link-button');

    expect(navigateByUrl).toHaveBeenCalledWith('/customer/book');
  });
});
