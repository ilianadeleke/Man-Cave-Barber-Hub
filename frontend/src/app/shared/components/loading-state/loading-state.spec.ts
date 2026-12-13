import { ComponentFixture, TestBed } from '@angular/core/testing';
import { LoadingState } from './loading-state';

describe('LoadingState', () => {
  let fixture: ComponentFixture<LoadingState>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [LoadingState] }).compileComponents();
    fixture = TestBed.createComponent(LoadingState);
    fixture.componentRef.setInput('label', 'Loading…');
  });

  it('shows 3 skeleton cards by default', async () => {
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelectorAll('app-card').length).toBe(3);
  });

  it('announces the label and hides the skeleton from screen readers', async () => {
    fixture.componentRef.setInput('count', 2);
    await fixture.whenStable();
    const el: HTMLElement = fixture.nativeElement;
    expect(el.querySelector('[role="status"]')!.textContent).toContain('Loading…');
    expect(el.querySelectorAll('app-card').length).toBe(2);
    expect(el.querySelector('.grid')!.getAttribute('aria-hidden')).toBe('true');
  });
});
