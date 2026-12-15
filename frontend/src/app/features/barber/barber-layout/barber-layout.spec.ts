import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { TranslateService, provideTranslateService } from '@ngx-translate/core';
import { BarberLayout } from './barber-layout';

describe('BarberLayout', () => {
  it('links to My Availability in the side nav', async () => {
    await TestBed.configureTestingModule({
      imports: [BarberLayout],
      providers: [provideRouter([]), provideTranslateService({ fallbackLang: 'en' })],
    }).compileComponents();
    const translate = TestBed.inject(TranslateService);
    translate.setTranslation('en', {
      barber: { nav: { label: 'Barber menu', section: 'Barber', availability: 'My Availability' } },
    });
    translate.use('en');

    const fixture = TestBed.createComponent(BarberLayout);
    fixture.detectChanges();
    await fixture.whenStable();

    const link: HTMLAnchorElement = fixture.nativeElement.querySelector('.nav ul a');
    expect(link.textContent).toContain('My Availability');
    expect(link.getAttribute('href')).toBe('/barber/availability');
    expect(fixture.nativeElement.querySelector('.eyebrow').textContent).toContain('Barber');
  });
});
