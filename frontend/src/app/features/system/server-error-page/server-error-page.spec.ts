import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { provideTranslateService } from '@ngx-translate/core';
import { ErrorPageService } from '../../../core/errors/error-pages';
import { ServerErrorPage } from './server-error-page';

describe('ServerErrorPage', () => {
  let retry: ReturnType<typeof vi.fn>;
  let page: HTMLElement;
  let fixture: ComponentFixture<ServerErrorPage>;
  const context = signal<{ status: number | null; requestId: string | null }>({
    status: null,
    requestId: null,
  });

  beforeEach(async () => {
    retry = vi.fn();
    context.set({ status: 503, requestId: '3f2b8c1e-0000-4000-8000-000000000001' });
    TestBed.configureTestingModule({
      imports: [ServerErrorPage],
      providers: [
        provideRouter([]),
        provideTranslateService(),
        { provide: ErrorPageService, useValue: { retry, context } },
      ],
    });
    fixture = TestBed.createComponent(ServerErrorPage);
    await fixture.whenStable();
    page = fixture.nativeElement;
  });

  it('shows the real status, the title and the message', () => {
    expect(page.querySelector('.code')?.textContent).toContain('503');
    expect(page.querySelector('h1')?.textContent).toContain('system.serverError.title');
    expect(page.textContent).toContain('system.serverError.message');
  });

  it('shows the reference used to search the logs', () => {
    // No translations are loaded here, so only the key is rendered.
    expect(page.querySelector('.reference')?.textContent).toContain('errors.reference');
  });

  it('shows no code or reference when no request opened the page', async () => {
    context.set({ status: null, requestId: null });
    await fixture.whenStable();

    expect(page.querySelector('.code')).toBeNull();
    expect(page.querySelector('.reference')).toBeNull();
  });

  it('tries the page again', () => {
    page.querySelector<HTMLButtonElement>('button.btn-primary')!.click();
    expect(retry).toHaveBeenCalled();
  });

  it('links back home', () => {
    expect(page.querySelector('a.btn-secondary')?.getAttribute('href')).toBe('/');
  });
});
