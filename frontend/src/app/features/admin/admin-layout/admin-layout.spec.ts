import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { TranslateService, provideTranslateService } from '@ngx-translate/core';
import { AdminLayout } from './admin-layout';

describe('AdminLayout', () => {
  it('shows a Settings link in the side nav', async () => {
    await TestBed.configureTestingModule({
      imports: [AdminLayout],
      providers: [provideRouter([]), provideTranslateService({ fallbackLang: 'en' })],
    }).compileComponents();
    const translate = TestBed.inject(TranslateService);
    translate.setTranslation('en', {
      admin: { nav: { settings: 'Settings', dashboard: 'Dashboard' } },
    });
    translate.use('en');

    const fixture = TestBed.createComponent(AdminLayout);
    fixture.detectChanges();
    await fixture.whenStable();

    const settings: HTMLAnchorElement = fixture.nativeElement.querySelector('.settings-link');
    expect(settings.textContent).toContain('Settings');
    expect(settings.getAttribute('href')).toBe('/admin/settings');
  });

  it('shows a Services and Pricing link in the side nav', async () => {
    await TestBed.configureTestingModule({
      imports: [AdminLayout],
      providers: [provideRouter([]), provideTranslateService({ fallbackLang: 'en' })],
    }).compileComponents();
    const translate = TestBed.inject(TranslateService);
    translate.setTranslation('en', {
      admin: {
        nav: { dashboard: 'Dashboard', services: 'Services and Pricing', settings: 'Settings' },
      },
    });
    translate.use('en');

    const fixture = TestBed.createComponent(AdminLayout);
    fixture.detectChanges();
    await fixture.whenStable();

    const links: HTMLAnchorElement[] = Array.from(
      fixture.nativeElement.querySelectorAll('.nav ul a'),
    );
    const services = links.find((link) => link.getAttribute('href') === '/admin/services');
    expect(services?.textContent).toContain('Services and Pricing');
  });
});
