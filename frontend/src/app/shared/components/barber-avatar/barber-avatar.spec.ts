import { TestBed } from '@angular/core/testing';
import { provideTranslateService, TranslateService } from '@ngx-translate/core';
import { BarberAvatar } from './barber-avatar';

describe('BarberAvatar', () => {
  it('localizes the alt text and falls back when a photo cannot load', async () => {
    TestBed.configureTestingModule({
      imports: [BarberAvatar],
      providers: [provideTranslateService()],
    });
    const translate = TestBed.inject(TranslateService);
    translate.setTranslation('en', { images: { alt: 'Photo of {{name}}' } });
    translate.setTranslation('fr', { images: { alt: 'Photo de {{name}}' } });
    translate.use('en');
    const fixture = TestBed.createComponent(BarberAvatar);
    fixture.componentRef.setInput('firstName', 'Sam');
    fixture.componentRef.setInput('lastName', 'Fade');
    fixture.componentRef.setInput('url', 'https://example.com/photo.png');
    await fixture.whenStable();
    const element = fixture.nativeElement as HTMLElement;
    expect(element.querySelector('img')?.alt).toBe('Photo of Sam Fade');
    translate.use('fr');
    await fixture.whenStable();
    expect(element.querySelector('img')?.alt).toBe('Photo de Sam Fade');
    element.querySelector('img')!.dispatchEvent(new Event('error'));
    await fixture.whenStable();
    expect(element.querySelector('img')).toBeNull();
    expect(element.querySelector('.placeholder')?.textContent).toContain('SF');
    fixture.componentRef.setInput('url', 'https://example.com/replacement.png');
    await fixture.whenStable();
    expect(element.querySelector('img')?.getAttribute('src')).toBe(
      'https://example.com/replacement.png',
    );
  });
});
