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
        { provide: AuthService, useValue: mockAuthorizationUser() },
      ],
    }).compileComponents();
  });

  it('should create the app', () => {
    const fixture = TestBed.createComponent(App);
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('no longer shows an inline access message (UI-02 uses the Access denied page)', async () => {
    const fixture = TestBed.createComponent(App);
    await TestBed.inject(Router).navigateByUrl('/?accessDenied=1');
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelector('.access-denied')).toBeNull();
  });
});
