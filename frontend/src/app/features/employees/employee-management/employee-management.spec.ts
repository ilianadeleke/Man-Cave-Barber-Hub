import { of } from 'rxjs';
import { provideTranslateService } from '@ngx-translate/core';
import { EmployeeApiClient } from '../services/employee-api-client';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { EmployeeManagement } from './employee-management';

describe('EmployeeManagement', () => {
  let component: EmployeeManagement;
  let fixture: ComponentFixture<EmployeeManagement>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EmployeeManagement],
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

    fixture = TestBed.createComponent(EmployeeManagement);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('shows real active and inactive employee counts', async () => {
    const barber = {
      barberId: 'barber-1',
      firstName: 'Alex',
      lastName: 'Martin',
      email: 'alex@example.com',
      phoneNumber: '5145550123',
      barberPercentage: 60,
      shopPercentage: 40,
      barberStatus: 'ACTIVE' as const,
      bio: null,
      profilePhotoUrl: null,
      serviceIds: [],
    };
    component.employees.set([
      barber,
      { ...barber, barberId: 'barber-2', barberStatus: 'INACTIVE' },
    ]);
    await fixture.whenStable();

    const counts = Array.from(
      (fixture.nativeElement as HTMLElement).querySelectorAll('.summary-value'),
      (element) => element.textContent?.trim(),
    );
    expect(counts).toEqual(['2', '1', '1']);
  });
});
