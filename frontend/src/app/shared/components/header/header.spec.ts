import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { TranslateService, provideTranslateService } from '@ngx-translate/core';
import { Header } from './header';
import { mockAuthorizationUser } from '../../../core/auth/authorization-test-support';
import { UserRole } from '../../../core/auth/authorization.config';

describe('Header', () => {
  let fixture: ComponentFixture<Header>;

  async function setup(role: UserRole | null) {
    await TestBed.configureTestingModule({
      imports: [Header],
      providers: [
        provideRouter([]),
        provideTranslateService({ fallbackLang: 'en' }),
        { provide: AuthService, useValue: mockAuthorizationUser(role) },
      ],
    }).compileComponents();
    const translate = TestBed.inject(TranslateService);
    translate.setTranslation('en', {
      nav: { login: 'Log in' },
      header: {
        menu: 'Menu',
        mainNavigation: 'Main navigation',
        bookNow: 'Book now',
        logout: 'Log out',
        greeting: 'Hi, {{name}}',
      },
    });
    translate.use('en');
    fixture = TestBed.createComponent(Header);
    fixture.detectChanges();
    await fixture.whenStable();
    return Array.from(
      fixture.nativeElement.querySelectorAll('a') as NodeListOf<HTMLAnchorElement>,
    ).map((link) => link.getAttribute('href'));
  }

  it('shows login and public links but no restricted links to guests', async () => {
    const links = await setup(null);
    expect(links).toContain('/login');
    expect(links).toContain('/services');
    expect(links).toContain('/barbers');
    expect(links).not.toContain('/about');
    expect(links).not.toContain('/contact');
    expect(links).not.toContain('/customer/book');
    expect(links).not.toContain('/admin');
    expect(links).toContain('/signup');
  });

  it('shows customer dashboard and booking only to customers', async () => {
    const links = await setup('CUSTOMER');
    expect(links).toContain('/customer');
    expect(links).toContain('/customer/book');
    expect(links).not.toContain('/admin');
    expect(links).not.toContain('/barber');
    expect(fixture.nativeElement.textContent).toContain('Hi, Alex');
    expect(fixture.nativeElement.querySelector('.greeting').title).toContain('Alex');
    expect(links).not.toContain('/signup');
  });

  it('shows barber dashboard but no admin or customer links to barbers', async () => {
    const links = await setup('BARBER');
    expect(links).toContain('/barber');
    expect(links).not.toContain('/customer/book');
    expect(links).not.toContain('/admin');
    expect(links).not.toContain('/customer');
  });

  it('shows admin dashboard but no booking or barber links to admins', async () => {
    const links = await setup('ADMIN');
    expect(links).toContain('/admin');
    expect(links).not.toContain('/customer/book');
    expect(links).not.toContain('/barber');
    expect(links).not.toContain('/customer');
    expect(fixture.nativeElement.textContent).toContain('Log out');
  });

  it('opens and closes the mobile menu with the correct expanded state', async () => {
    await setup(null);
    const toggle = fixture.nativeElement.querySelector('.menu-toggle') as HTMLButtonElement;
    const nav = fixture.nativeElement.querySelector('#main-navigation') as HTMLElement;
    const actions = fixture.nativeElement.querySelector('#header-account-actions') as HTMLElement;
    expect(toggle.getAttribute('aria-controls')).toBe(`${nav.id} ${actions.id}`);
    expect(toggle.getAttribute('aria-label')).toBe('Menu');
    expect(toggle.getAttribute('aria-expanded')).toBe('false');
    toggle.click();
    fixture.detectChanges();
    expect(toggle.getAttribute('aria-expanded')).toBe('true');
    expect(nav.classList.contains('menu-open')).toBe(true);
    expect(actions.classList.contains('menu-open')).toBe(true);
    expect(toggle.textContent).toContain('✕');
    nav.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }));
    fixture.detectChanges();
    expect(toggle.getAttribute('aria-expanded')).toBe('false');
    expect(nav.classList.contains('menu-open')).toBe(false);
    expect(actions.classList.contains('menu-open')).toBe(false);
    expect(toggle.textContent).toContain('☰');
  });

  it('closes the mobile menu when clicking outside the header', async () => {
    await setup(null);
    const toggle = fixture.nativeElement.querySelector('.menu-toggle') as HTMLButtonElement;
    toggle.click();
    fixture.detectChanges();
    fixture.nativeElement
      .querySelector('.actions')
      .dispatchEvent(new MouseEvent('click', { bubbles: true }));
    expect(fixture.componentInstance.menuOpen()).toBe(true);
    document.body.dispatchEvent(new MouseEvent('click', { bubbles: true }));
    fixture.detectChanges();
    expect(toggle.getAttribute('aria-expanded')).toBe('false');
  });
});
