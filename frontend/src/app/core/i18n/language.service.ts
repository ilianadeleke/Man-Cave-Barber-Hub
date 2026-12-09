import { DOCUMENT, Injectable, computed, inject, signal } from '@angular/core';
import { TranslateService } from '@ngx-translate/core';
import { Observable } from 'rxjs';

export type Language = 'en' | 'fr';

const STORAGE_KEY = 'mcbh.language';
const DEFAULT_LANGUAGE: Language = 'en';

@Injectable({ providedIn: 'root' })
export class LanguageService {
  private translate = inject(TranslateService);
  private document = inject(DOCUMENT);

  readonly current = signal<Language>(DEFAULT_LANGUAGE);

  readonly locale = computed(() => (this.current() === 'fr' ? 'fr-CA' : 'en-CA'));

  init(): Observable<unknown> {
    return this.apply(this.savedLanguage() ?? DEFAULT_LANGUAGE);
  }

  setLanguage(lang: Language): Observable<unknown> {
    localStorage.setItem(STORAGE_KEY, lang);
    return this.apply(lang);
  }

  toggle(): Observable<unknown> {
    return this.setLanguage(this.current() === 'en' ? 'fr' : 'en');
  }

  private apply(lang: Language): Observable<unknown> {
    this.current.set(lang);
    this.document.documentElement.lang = lang;
    return this.translate.use(lang);
  }

  private savedLanguage(): Language | null {
    const saved = localStorage.getItem(STORAGE_KEY);
    return saved === 'en' || saved === 'fr' ? saved : null;
  }
}
