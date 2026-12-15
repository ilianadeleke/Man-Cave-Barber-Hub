import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { ErrorPageService } from '../../../core/errors/error-pages';
import { OfflinePage } from './offline-page';

describe('OfflinePage', () => {
  let retry: ReturnType<typeof vi.fn>;
  let page: HTMLElement;

  beforeEach(async () => {
    retry = vi.fn();
    TestBed.configureTestingModule({
      imports: [OfflinePage],
      providers: [
        provideRouter([]),
        provideTranslateService(),
        { provide: ErrorPageService, useValue: { retry } },
      ],
    });
    const fixture = TestBed.createComponent(OfflinePage);
    await fixture.whenStable();
    page = fixture.nativeElement;
  });

  it('shows the offline title without a status code', () => {
    expect(page.querySelector('h1')?.textContent).toContain('system.offline.title');
    expect(page.querySelector('.code')).toBeNull();
  });

  it('tries again when the button is clicked', () => {
    page.querySelector<HTMLButtonElement>('button.btn-primary')!.click();
    expect(retry).toHaveBeenCalledTimes(1);
  });

  it('reloads the page by itself when the connection comes back', () => {
    window.dispatchEvent(new Event('online'));
    expect(retry).toHaveBeenCalledTimes(1);
  });

  it('links back home', () => {
    expect(page.querySelector('a.btn-secondary')?.getAttribute('href')).toBe('/');
  });
});
