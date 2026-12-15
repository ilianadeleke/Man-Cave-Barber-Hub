import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { SystemPage } from './system-page';

@Component({
  imports: [SystemPage],
  template: `
    <app-system-page icon="lock" tone="error" [code]="code" title="Denied" message="Ask the shop.">
      <button actions type="button">Home</button>
      <p class="extra">More</p>
    </app-system-page>
  `,
})
class Host {
  code: string | null = '403';
}

describe('SystemPage', () => {
  async function render(code: string | null = '403') {
    const fixture = TestBed.createComponent(Host);
    fixture.componentInstance.code = code;
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('shows the code, the title as the page h1 and the message', async () => {
    const page = await render();

    expect(page.querySelector('.code')?.textContent).toContain('403');
    expect(page.querySelector('h1')?.textContent).toContain('Denied');
    expect(page.textContent).toContain('Ask the shop.');
  });

  it('hides the code when there is none', async () => {
    const page = await render(null);
    expect(page.querySelector('.code')).toBeNull();
  });

  it('puts the buttons in the actions row and other content under it', async () => {
    const page = await render();

    expect(page.querySelector('.actions button')?.textContent).toContain('Home');
    expect(page.querySelector('.actions .extra')).toBeNull();
    expect(page.querySelector('.extra')).not.toBeNull();
  });

  it('applies the tone and hides the icon from screen readers', async () => {
    const page = await render();
    const icon = page.querySelector('.icon');

    expect(icon?.classList).toContain('tone-error');
    expect(icon?.getAttribute('aria-hidden')).toBe('true');
  });
});
