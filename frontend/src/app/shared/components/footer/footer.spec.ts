import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { provideTranslateService } from '@ngx-translate/core';
import { Footer } from './footer';
import { mockAuthorizationUser } from '../../../core/auth/authorization-test-support';
import { UserRole } from '../../../core/auth/authorization.config';
import { ShopInfoService } from '../../../core/billing/shop-info.service';

describe('Footer', () => {
  async function links(role: UserRole | null) {
    await TestBed.configureTestingModule({
      imports: [Footer],
      providers: [
        provideRouter([]),
        provideTranslateService(),
        { provide: AuthService, useValue: mockAuthorizationUser(role) },
      ],
    }).compileComponents();
    const fixture: ComponentFixture<Footer> = TestBed.createComponent(Footer);
    fixture.detectChanges();
    await fixture.whenStable();
    return fixture.componentInstance.links().map((link) => link.path);
  }

  it('hides booking from guests', async () =>
    expect(await links(null)).not.toContain('/customer/book'));
  it('hides booking from barbers', async () =>
    expect(await links('BARBER')).not.toContain('/customer/book'));
  it('hides booking from admins', async () =>
    expect(await links('ADMIN')).not.toContain('/customer/book'));
  it('shows booking to customers', async () =>
    expect(await links('CUSTOMER')).toContain('/customer/book'));
  it('shows sign up to guests', async () => expect(await links(null)).toContain('/signup'));
  it('hides sign up once logged in', async () =>
    expect(await links('CUSTOMER')).not.toContain('/signup'));

  it('shows the shop address once it is loaded', async () => {
    await links(null);
    const fixture = TestBed.createComponent(Footer);
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelector('.address')).toBeNull();

    TestBed.inject(ShopInfoService).set({
      businessName: 'Man Cave Barber Studio',
      phone: '+15146042040',
      street: '3678 Ch. de Chambly',
      city: 'Longueuil',
      province: 'QC',
      postalCode: 'J4L 1N8',
    });
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelector('.address').textContent).toContain(
      '3678 Ch. de Chambly, Longueuil',
    );
  });
});
