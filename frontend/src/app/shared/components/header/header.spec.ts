import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Header } from './header';
import { provideRouter } from '@angular/router';

describe('Header', () => {
  let component: Header;
  let fixture: ComponentFixture<Header>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Header],
      providers: [provideRouter([])]
    }).compileComponents();

    fixture = TestBed.createComponent(Header);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('shows Log in and Book now when logged out', () => {
    const text = fixture.nativeElement.textContent;
    expect(text).toContain('Log in');
    expect(text).toContain('Book now');
  });

  it('shows the user name and Log out when logged in', async () => {
    fixture.componentRef.setInput('isLoggedIn', true);
    fixture.componentRef.setInput('userName', 'Alex');
    await fixture.whenStable();

    const text = fixture.nativeElement.textContent;
    expect(text).toContain('Hi, Alex');
    expect(text).toContain('Log out');
  });
});
