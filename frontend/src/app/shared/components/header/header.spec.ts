import { ComponentFixture, TestBed } from '@angular/core/testing';

import { provideRouter } from '@angular/router';
import { TranslateService, provideTranslateService } from '@ngx-translate/core';
import { Header } from './header';

describe('Header', () => {
  let component: Header;
  let fixture: ComponentFixture<Header>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Header],

      providers: [provideRouter([]), provideTranslateService({ fallbackLang: 'en' })],
    }).compileComponents();

    // Give the test a few English words instead of loading en.json.
    const translate = TestBed.inject(TranslateService);
    translate.setTranslation('en', {
      nav: { login: 'Log in' },
      header: { bookNow: 'Book now', logout: 'Log out', greeting: 'Hi, {{name}}' },
    });
    translate.use('en');


    fixture = TestBed.createComponent(Header);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('shows Log in and Book now when logged out', () => {
    const text = fixture.nativeElement.textContent;
    expect(text).toContain('Log in');
    expect(text).toContain('Book now');
  });

  it('shows the user name and Log out when logged in', async () => {
    fixture.componentRef.setInput('isLoggedIn', true);
    fixture.componentRef.setInput('userName', 'Alex');
    await fixture.whenStable();

    const text = fixture.nativeElement.textContent;
    expect(text).toContain('Hi, Alex');
    expect(text).toContain('Log out');
  });
});
