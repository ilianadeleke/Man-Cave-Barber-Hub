import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { TranslateService, provideTranslateService } from '@ngx-translate/core';
import { App } from './app';
import { mockAuthorizationUser } from './core/auth/authorization-test-support';

@Component({ template: '' })
class TestPage {}

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideRouter([{ path: '', component: TestPage }]),
        provideTranslateService(),
        { provide: AuthService, useValue: mockAuthorizationUser() },
      ],
    }).compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(App);
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('displays a localized permission message after a denied redirect', async () => {
    const translate = TestBed.inject(TranslateService);
    translate.setTranslation('en', { authorization: { denied: 'Access denied' } });
    translate.setTranslation('fr', { authorization: { denied: 'Accès refusé' } });
    translate.use('en');
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    const router = TestBed.inject(Router);
    await router.navigateByUrl('/?accessDenied=1');
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[role="alert"]').textContent).toContain(
      'Access denied',
    );
    translate.use('fr');
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[role="alert"]').textContent).toContain(
      'Accès refusé',
    );
    await router.navigateByUrl('/');
    await fixture.whenStable();
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[role="alert"]')).toBeNull();
  });
});
