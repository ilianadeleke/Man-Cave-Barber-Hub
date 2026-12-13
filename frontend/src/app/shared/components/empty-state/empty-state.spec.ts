import { ComponentFixture, TestBed } from '@angular/core/testing';
import { EmptyState } from './empty-state';

describe('EmptyState', () => {
  let fixture: ComponentFixture<EmptyState>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [EmptyState] }).compileComponents();
    fixture = TestBed.createComponent(EmptyState);
    fixture.componentRef.setInput('title', 'Nothing here yet');
  });

  it('shows the title, and the message only when there is one', async () => {
    await fixture.whenStable();
    const el: HTMLElement = fixture.nativeElement;
    expect(el.querySelector('h2')!.textContent).toContain('Nothing here yet');
    expect(el.querySelector('p')).toBeNull();

    fixture.componentRef.setInput('message', 'Add the first service.');
    await fixture.whenStable();
    expect(el.querySelector('p')!.textContent).toContain('Add the first service.');
  });
});
