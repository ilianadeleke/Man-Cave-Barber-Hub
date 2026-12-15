import { ComponentFixture, TestBed } from '@angular/core/testing';
import { BarberCard } from './barber-card';
import { ActiveBarber } from '../../employees/services/employee-api-client';

const sam: ActiveBarber = {
  barberId: 'b-1',
  firstName: 'Sam',
  lastName: 'Fade',
  bio: 'Skin fades and beard trims.',
  profilePhotoUrl: null,
  serviceIds: ['s-1'],
};

describe('BarberCard', () => {
  let fixture: ComponentFixture<BarberCard>;
  let el: HTMLElement;

  async function render(barber: ActiveBarber) {
    fixture = TestBed.createComponent(BarberCard);
    fixture.componentRef.setInput('barber', barber); // a required input must be set BEFORE the first render
    await fixture.whenStable();
    el = fixture.nativeElement;
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({ imports: [BarberCard] }).compileComponents();
  });

  it('should create', async () => {
    await render(sam);
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('shows the full name and the bio', async () => {
    await render(sam);
    expect(el.querySelector('h3')?.textContent).toContain('Sam Fade');
    expect(el.textContent).toContain('Skin fades and beard trims.');
  });

  it('shows initials when there is no photo', async () => {
    await render(sam);
    expect(el.querySelector('img')).toBeNull();
    expect(el.querySelector('.placeholder')?.textContent?.trim()).toBe('SF');
  });

  it('shows the photo with the name as alt text', async () => {
    await render({ ...sam, profilePhotoUrl: 'https://example.com/sam.jpg' });
    const img = el.querySelector('img');
    expect(img?.getAttribute('src')).toBe('https://example.com/sam.jpg');
    expect(img?.getAttribute('alt')).toBe('Sam Fade');
  });

  it('hides the bio when there is none', async () => {
    await render({ ...sam, bio: null });
    expect(el.querySelector('.bio')).toBeNull();
  });
});
