import { TestBed } from '@angular/core/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { firstValueFrom } from 'rxjs';
import { LanguageService } from './language.service';

describe('LanguageService', () => {
  let service: LanguageService;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({ providers: [provideTranslateService()] });
    service = TestBed.inject(LanguageService);
  });

  it('uses English when nothing is saved', async () => {
    await firstValueFrom(service.init());
    expect(service.current()).toBe('en');
    expect(document.documentElement.lang).toBe('en');
  });

  it('remembers the language the user picked', async () => {
    await firstValueFrom(service.setLanguage('fr'));
    expect(service.current()).toBe('fr');
    expect(localStorage.getItem('mcbh.language')).toBe('fr');
    expect(document.documentElement.lang).toBe('fr');
  });

  it('starts in the saved language', async () => {
    localStorage.setItem('mcbh.language', 'fr');
    await firstValueFrom(service.init());
    expect(service.current()).toBe('fr');
  });

  it('switches between English and French', async () => {
    await firstValueFrom(service.init());
    await firstValueFrom(service.toggle());
    expect(service.current()).toBe('fr');
    await firstValueFrom(service.toggle());
    expect(service.current()).toBe('en');
  });
});
