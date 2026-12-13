import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { Router, UrlTree, provideRouter } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { Observable, firstValueFrom, of, throwError } from 'rxjs';
import { AccountService } from './account.service';
import { mockAuthorizationUser } from './authorization-test-support';
import { UserRole } from './authorization.config';
import { postLoginGuard } from './post-login.guard';

describe('postLoginGuard', () => {
  let accounts: { getMyProfile: ReturnType<typeof vi.fn> };

  function setUp(role: UserRole | null) {
    accounts = { getMyProfile: vi.fn(() => of({})) };
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: mockAuthorizationUser(role) },
        { provide: AccountService, useValue: accounts },
      ],
    });
  }

  async function run(): Promise<string> {
    const result = TestBed.runInInjectionContext(() => postLoginGuard({} as never, {} as never));
    const tree = await firstValueFrom(result as Observable<UrlTree>);
    return TestBed.inject(Router).serializeUrl(tree);
  }

  it('sends an admin to /admin', async () => {
    setUp('ADMIN');
    expect(await run()).toBe('/admin');
  });

  it('sends a barber to /barber', async () => {
    setUp('BARBER');
    expect(await run()).toBe('/barber');
  });

  it('sends a customer with a profile to /customer', async () => {
    setUp('CUSTOMER');
    expect(await run()).toBe('/customer');
  });

  it('sends a customer without a profile to /signup/complete', async () => {
    setUp('CUSTOMER');
    accounts.getMyProfile.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 404 })));
    expect(await run()).toBe('/signup/complete');
  });

  it('sends a visitor who is not logged in to /login', async () => {
    setUp(null);
    expect(await run()).toBe('/login');
  });
});
