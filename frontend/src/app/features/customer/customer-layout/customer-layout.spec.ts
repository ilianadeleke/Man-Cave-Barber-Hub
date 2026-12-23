import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { TranslateService, provideTranslateService } from '@ngx-translate/core';
import { CustomerLayout } from './customer-layout';

describe('CustomerLayout', () => {
  it('links to booking and to the account in the side nav', async () => {
    await TestBed.configureTestingModule({
      imports: [CustomerLayout],
      providers: [provideRouter([]), provideTranslateService({ fallbackLang: 'en' })],
    }).compileComponents();
    const translate = TestBed.inject(TranslateService);
    translate.setTranslation('en', {
      customer: {
        nav: {
          label: 'Customer menu',
          section: 'Customer',
          book: 'Book an appointment',
          account: 'My account',
        },
      },
    });
    translate.use('en');

    const fixture = TestBed.createComponent(CustomerLayout);
    fixture.detectChanges();
    await fixture.whenStable();

    const links = [...fixture.nativeElement.querySelectorAll('.nav ul a')].map(
      (a: HTMLAnchorElement) => [a.textContent.trim(), a.getAttribute('href')],
    );
    expect(links).toEqual([
      ['Book an appointment', '/customer/book'],
      ['My account', '/customer'],
    ]);
    expect(fixture.nativeElement.querySelector('nav').getAttribute('aria-label')).toBe(
      'Customer menu',
    );
    expect(fixture.nativeElement.querySelector('.eyebrow').textContent).toContain('Customer');
  });
});
