import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { provideTranslateService } from '@ngx-translate/core';
import { Observable, of, throwError } from 'rxjs';
import { AccountService } from '../../../core/auth/account.service';
import { CompleteProfilePage } from './complete-profile-page';

describe('CompleteProfilePage', () => {
  let accountService: {
    getMyProfile: ReturnType<typeof vi.fn>;
    completeProfile: ReturnType<typeof vi.fn>;
  };
  let auth: { user$: Observable<unknown>; logout: ReturnType<typeof vi.fn> };
  let navigateByUrl: ReturnType<typeof vi.spyOn>;

  const notFound = () => throwError(() => new HttpErrorResponse({ status: 404 }));

  async function create() {
    await TestBed.configureTestingModule({
      imports: [CompleteProfilePage],
      providers: [
        provideRouter([]),
        provideTranslateService(),
        { provide: AccountService, useValue: accountService },
        { provide: AuthService, useValue: auth },
      ],
    }).compileComponents();
    navigateByUrl = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);

    const fixture = TestBed.createComponent(CompleteProfilePage);
    await fixture.whenStable();
    return fixture;
  }

  beforeEach(() => {
    localStorage.clear();
    accountService = { getMyProfile: vi.fn(), completeProfile: vi.fn() };
    auth = {
      user$: of({
        email: 'alex@gmail.com',
        given_name: 'Alex',
        family_name: 'Martin',
        email_verified: true,
      }),
      logout: vi.fn(() => of(undefined)),
    };
  });

  it('goes home when the customer already has a profile', async () => {
    accountService.getMyProfile.mockReturnValue(of({ customerId: 'c-1' }));

    await create();

    expect(navigateByUrl).toHaveBeenCalledWith('/');
  });

  it('shows the form with the name from Google when there is no profile yet', async () => {
    accountService.getMyProfile.mockReturnValue(notFound());

    const fixture = await create();

    expect(fixture.componentInstance.form.getRawValue()).toEqual({
      firstName: 'Alex',
      lastName: 'Martin',
      phoneNumber: '',
    });
    const email = fixture.nativeElement.querySelector('#profile-email') as HTMLInputElement;
    expect(email.value).toBe('alex@gmail.com');
  });

  it('saves the profile and goes home', async () => {
    accountService.getMyProfile.mockReturnValue(notFound());
    accountService.completeProfile.mockReturnValue(of({ emailVerified: true }));
    const fixture = await create();

    fixture.componentInstance.form.patchValue({ phoneNumber: '514-555-0123' });
    fixture.nativeElement.querySelector('form').dispatchEvent(new Event('submit'));
    await fixture.whenStable();

    expect(accountService.completeProfile).toHaveBeenCalledWith({
      firstName: 'Alex',
      lastName: 'Martin',
      phoneNumber: '514-555-0123',
      preferredLanguage: 'EN',
    });
    expect(navigateByUrl).toHaveBeenCalledWith('/');
  });

  it('explains that the email already has an account and offers to log in', async () => {
    accountService.getMyProfile.mockReturnValue(notFound());
    accountService.completeProfile.mockReturnValue(
      throwError(
        () => new HttpErrorResponse({ status: 409, error: { fieldErrors: { email: 'used' } } }),
      ),
    );
    const fixture = await create();

    fixture.componentInstance.form.patchValue({ phoneNumber: '514-555-0123' });
    fixture.nativeElement.querySelector('form').dispatchEvent(new Event('submit'));
    await fixture.whenStable();

    expect(fixture.nativeElement.textContent).toContain('auth.completeProfile.emailTakenTitle');
    (fixture.nativeElement.querySelector('button') as HTMLButtonElement).click();
    expect(auth.logout).toHaveBeenCalled();
  });
});
