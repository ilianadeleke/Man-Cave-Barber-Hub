import { ComponentFixture, TestBed } from '@angular/core/testing';
import { SectionHeading } from './section-heading';

describe('SectionHeading', () => {
  let fixture: ComponentFixture<SectionHeading>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [SectionHeading] }).compileComponents();
    fixture = TestBed.createComponent(SectionHeading);
    fixture.componentRef.setInput('title', 'Services');
  });

  it('renders an h1 by default and hides an empty subtitle', async () => {
    await fixture.whenStable();
    const el: HTMLElement = fixture.nativeElement;
    expect(el.querySelector('h1')!.textContent).toContain('Services');
    expect(el.querySelector('.subtitle')).toBeNull();
  });

  it('renders an h2 and the subtitle when asked', async () => {
    fixture.componentRef.setInput('level', 2);
    fixture.componentRef.setInput('subtitle', '3 services');
    await fixture.whenStable();
    const el: HTMLElement = fixture.nativeElement;
    expect(el.querySelector('h1')).toBeNull();
    expect(el.querySelector('h2')!.textContent).toContain('Services');
    expect(el.querySelector('.subtitle')!.textContent).toContain('3 services');
  });
});
