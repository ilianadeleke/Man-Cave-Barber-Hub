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
});
