import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { Observable, of, throwError } from 'rxjs';
import { CancellationPolicyForm } from './cancellation-policy-form';
import { CancellationPolicy, CancellationPolicyService } from './cancellation-policy.service';

const stored: CancellationPolicy = { noticeHours: 24, updatedAt: '2026-12-30T12:00:00Z' };

describe('CancellationPolicyForm', () => {
  let fixture: ComponentFixture<CancellationPolicyForm>;
  let save: ReturnType<typeof vi.fn>;

  async function open(
    get: () => Observable<CancellationPolicy> = () => of(stored),
    saveFn: (hours: number) => Observable<CancellationPolicy> = (hours) =>
      of({ ...stored, noticeHours: hours }),
  ): Promise<HTMLElement> {
    save = vi.fn(saveFn);
    TestBed.configureTestingModule({
      providers: [
        provideTranslateService(),
        { provide: CancellationPolicyService, useValue: { get: vi.fn(get), save } },
      ],
    });
    fixture = TestBed.createComponent(CancellationPolicyForm);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  function type(el: HTMLElement, value: string): void {
    const input = el.querySelector('input') as HTMLInputElement;
    input.value = value;
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();
  }

  function submit(el: HTMLElement): void {
    (el.querySelector('form') as HTMLFormElement).dispatchEvent(new Event('submit'));
    fixture.detectChanges();
  }

  it('shows the saved notice and saves a new one', async () => {
    const el = await open();
    expect((el.querySelector('input') as HTMLInputElement).value).toBe('24');

    type(el, '48');
    submit(el);

    expect(save).toHaveBeenCalledWith(48);
    expect(el.querySelector('.saved')?.textContent).toContain('settings.cancellations.saved');
  });

  it('refuses a notice outside 0 to 168 or with decimals, without calling the API', async () => {
    const el = await open();

    for (const value of ['-1', '169', '2.5', '']) {
      type(el, value);
      submit(el);
    }

    expect(save).not.toHaveBeenCalled();
    expect(el.querySelector('#cancellation-notice-hours-error')).not.toBeNull();
  });

  it('shows a field error from the API', async () => {
    const el = await open(undefined, () =>
      throwError(
        () =>
          new HttpErrorResponse({
            status: 422,
            error: { fieldErrors: { noticeHours: 'error.policies.noticeRange' } },
          }),
      ),
    );

    type(el, '12');
    submit(el);

    expect(el.querySelector('#cancellation-notice-hours-error')).not.toBeNull();
  });

  it('shows a general error when saving fails', async () => {
    const el = await open(undefined, () => throwError(() => new HttpErrorResponse({ status: 0 })));

    type(el, '12');
    submit(el);

    expect(el.querySelector('[role="alert"]')?.textContent).toContain('auth.errors.unavailable');
  });

  it('offers Try again when the setting cannot be loaded', async () => {
    let calls = 0;
    const el = await open(() =>
      ++calls === 1 ? throwError(() => new HttpErrorResponse({ status: 500 })) : of(stored),
    );

    expect(el.querySelector('[role="alert"]')?.textContent).toContain(
      'settings.cancellations.loadFailed',
    );
    (el.querySelector('button') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(el.querySelector('input')).not.toBeNull();
  });
});
