import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TranslateService, provideTranslateService } from '@ngx-translate/core';
import { ErrorService } from '../../../core/errors/error.service';
import { ErrorToasts } from './error-toasts';

describe('ErrorToasts', () => {
  let fixture: ComponentFixture<ErrorToasts>;
  let errors: ErrorService;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ErrorToasts],
      providers: [provideTranslateService()],
    }).compileComponents();

    const translate = TestBed.inject(TranslateService);
    translate.setTranslation('en', { errors: { network: 'We could not reach the server.' } });
    translate.use('en');

    errors = TestBed.inject(ErrorService);
    fixture = TestBed.createComponent(ErrorToasts);
  });

  it('shows each message from ErrorService as an alert', async () => {
    errors.show('errors.network');
    await fixture.whenStable();

    const alerts = fixture.nativeElement.querySelectorAll('[role="alert"]');
    expect(alerts.length).toBe(1);
    expect(alerts[0].textContent).toContain('We could not reach the server.');
  });

  it('removes a message when its close button is clicked', async () => {
    errors.show('errors.network');
    await fixture.whenStable();

    fixture.nativeElement.querySelector('button').click();
    await fixture.whenStable();

    expect(errors.notices()).toEqual([]);
    expect(fixture.nativeElement.querySelectorAll('[role="alert"]').length).toBe(0);
  });
});
