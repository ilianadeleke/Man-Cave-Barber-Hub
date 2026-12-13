import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { FormField } from './form-field';

@Component({
  imports: [FormField],
  template: `<app-form-field fieldId="email" label="Email" [error]="error">
               <input id="email" class="input" /></app-form-field>`,
})
class Host { error: string | null = null; }

describe('FormField', () => {
  it('links the label to the projected input', async () => {
    const fixture = TestBed.createComponent(Host);
    await fixture.whenStable();
    const label: HTMLLabelElement = fixture.nativeElement.querySelector('label');
    expect(label.htmlFor).toBe('email');
    expect(fixture.nativeElement.querySelector('#email')).not.toBeNull();
  });

  it('shows the error with an id the input can point to', async () => {
    const fixture = TestBed.createComponent(Host);
    fixture.componentInstance.error = 'Please enter a valid email';
    fixture.changeDetectorRef.markForCheck();
    await fixture.whenStable();
    const error = fixture.nativeElement.querySelector('#email-error');
    expect(error.textContent).toContain('Please enter a valid email');
  });
});
