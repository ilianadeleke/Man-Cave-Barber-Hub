import { registerLocaleData } from '@angular/common';
import localeEnCa from '@angular/common/locales/en-CA';
import localeFrCa from '@angular/common/locales/fr-CA';
import { TestBed } from '@angular/core/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { firstValueFrom } from 'rxjs';
import { LanguageService } from '../../core/i18n/language.service';
import { LocalCurrencyPipe } from './local-currency.pipe';
import { LocalDatePipe } from './local-date.pipe';

describe('Local date and currency pipes', () => {
  let language: LanguageService;
  let datePipe: LocalDatePipe;
  let currencyPipe: LocalCurrencyPipe;
  const date = new Date(2026, 11, 4, 13, 0); // Dec 4, 2026, 1:00 PM

  beforeAll(() => {
    registerLocaleData(localeEnCa);
    registerLocaleData(localeFrCa);
  });

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({ providers: [provideTranslateService()] });
    language = TestBed.inject(LanguageService);
    datePipe = TestBed.runInInjectionContext(() => new LocalDatePipe());
    currencyPipe = TestBed.runInInjectionContext(() => new LocalCurrencyPipe());
  });

  it('formats in English by default', () => {
    expect(datePipe.transform(date, 'longDate')).toBe('December 4, 2026');
    expect(currencyPipe.transform(45)).toBe('$45.00');
  });

  it('formats in French after switching', async () => {
    await firstValueFrom(language.setLanguage('fr'));
    expect(datePipe.transform(date, 'longDate')).toBe('4 décembre 2026');
    expect(currencyPipe.transform(45)).toBe('45,00 $');
  });
});
