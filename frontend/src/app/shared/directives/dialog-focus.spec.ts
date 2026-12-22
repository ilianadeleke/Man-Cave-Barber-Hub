import { Component, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { DialogFocus } from './dialog-focus';

@Component({
  imports: [DialogFocus],
  template: `
    <button id="opener" type="button" (click)="open.set(true)">Open</button>
    <button id="behind" type="button">Behind</button>
    @if (open()) {
      <div appDialogFocus role="dialog">
        <button id="first" type="button">First</button>
        <button type="button" disabled>Disabled</button>
        <button id="last" type="button" (click)="open.set(false)">Close</button>
      </div>
    }
  `,
})
class Host {
  readonly open = signal(false);
}

describe('DialogFocus', () => {
  let fixture: ComponentFixture<Host>;
  const el = (id: string) => fixture.nativeElement.querySelector(`#${id}`) as HTMLElement;
  const tab = (target: HTMLElement, shiftKey = false) => {
    const event = new KeyboardEvent('keydown', {
      key: 'Tab',
      shiftKey,
      bubbles: true,
      cancelable: true,
    });
    target.dispatchEvent(event);
    return event;
  };

  beforeEach(async () => {
    fixture = TestBed.createComponent(Host);
    document.body.appendChild(fixture.nativeElement);
    await fixture.whenStable();
    el('opener').focus();
    el('opener').click();
    await fixture.whenStable();
  });

  afterEach(() => fixture.nativeElement.remove());

  it('moves Tab from the last control back to the first', () => {
    el('last').focus();
    const event = tab(el('last'));
    expect(event.defaultPrevented).toBe(true);
    expect(document.activeElement).toBe(el('first'));
  });

  it('moves Shift+Tab from the first control to the last, skipping disabled ones', () => {
    el('first').focus();
    const event = tab(el('first'), true);
    expect(event.defaultPrevented).toBe(true);
    expect(document.activeElement).toBe(el('last'));
  });

  it('lets Tab move normally between controls inside', () => {
    el('first').focus();
    expect(tab(el('first')).defaultPrevented).toBe(false);
  });

  it('gives focus back to the button that opened it when it closes', async () => {
    el('last').focus();
    el('last').click();
    await fixture.whenStable();
    expect(el('first')).toBeNull();
    expect(document.activeElement).toBe(el('opener'));
  });
});
