import { of } from 'rxjs';
import { provideTranslateService } from '@ngx-translate/core';
import { EmployeeApiClient } from '../../employees/services/employee-api-client';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { BookingPage } from './booking-page';

describe('BookingPage', () => {
  let component: BookingPage;
  let fixture: ComponentFixture<BookingPage>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [BookingPage],
      providers: [
        provideTranslateService({ fallbackLang: 'en' }),
        {
          provide: EmployeeApiClient,
          useValue: {
            getServices: () => of([]),
            getBarbers: () => of([]),
            getActiveBarbers: () => of([]),
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(BookingPage);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
