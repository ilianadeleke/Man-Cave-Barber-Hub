import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { AuthService } from '@auth0/auth0-angular';
import { provideTranslateService } from '@ngx-translate/core';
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
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: mockAuthorizationUser() },
      ],
    }).compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(App);
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('starts with a Skip to content link that moves focus to the main content', async () => {
    const fixture = TestBed.createComponent(App);
    document.body.appendChild(fixture.nativeElement);
    await fixture.whenStable();

    const focusable = fixture.nativeElement.querySelector('a, button') as HTMLAnchorElement;
    expect(focusable.classList).toContain('skip-link');
    expect(focusable.getAttribute('href')).toBe('#main-content');

    focusable.click();
    expect(document.activeElement).toBe(fixture.nativeElement.querySelector('main#main-content'));
    fixture.nativeElement.remove();
  });

  it('no longer shows an inline access message (UI-02 uses the Access denied page)', async () => {
    const fixture = TestBed.createComponent(App);
    await TestBed.inject(Router).navigateByUrl('/?accessDenied=1');
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelector('.access-denied')).toBeNull();
  });
});
