import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TranslateService, provideTranslateService } from '@ngx-translate/core';
import { AppError } from '../../../core/errors/app-error';
import { ErrorBanner } from './error-banner';

const saveFailed: AppError = {
  status: 500,
  messageKey: 'errors.unexpected',
  message: null,
  fieldErrors: {},
  requestId: '3f2b8c1e-0000-4000-8000-000000000001',
};

describe('ErrorBanner', () => {
  let fixture: ComponentFixture<ErrorBanner>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ErrorBanner],
      providers: [provideTranslateService()],
    }).compileComponents();

    const translate = TestBed.inject(TranslateService);
    translate.setTranslation('en', {
      errors: { unexpected: 'Something went wrong.', reference: 'Reference: {{ref}}' },
    });
    translate.use('en');

    fixture = TestBed.createComponent(ErrorBanner);
  });

  it('shows nothing without an error', async () => {
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelector('[role="alert"]')).toBeNull();
  });

  it('shows the message and the reference', async () => {
    fixture.componentRef.setInput('error', saveFailed);
    await fixture.whenStable();

    const alert: HTMLElement = fixture.nativeElement.querySelector('[role="alert"]');
    expect(alert.textContent).toContain('Something went wrong.');
    expect(alert.textContent).toContain('Reference: 3F2B8C1E');
  });

  it('shows the message translated by the server when there is one', async () => {
    fixture.componentRef.setInput('error', {
      ...saveFailed,
      status: 409,
      message: 'This record already exists.',
    });
    await fixture.whenStable();

    const alert: HTMLElement = fixture.nativeElement.querySelector('[role="alert"]');
    expect(alert.textContent).toContain('This record already exists.');
  });

  it('tells the parent when the user closes it', async () => {
    let closed = false;
    fixture.componentInstance.dismissed.subscribe(() => (closed = true));
    fixture.componentRef.setInput('error', saveFailed);
    await fixture.whenStable();

    fixture.nativeElement.querySelector('button').click();
    expect(closed).toBe(true);
  });
});
