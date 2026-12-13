import { of } from 'rxjs';
import { provideTranslateService } from '@ngx-translate/core';
import { EmployeeApiClient } from '../services/employee-api-client';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { EmployeeForm } from './employee-form';

describe('EmployeeForm', () => {
  let component: EmployeeForm;
  let fixture: ComponentFixture<EmployeeForm>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EmployeeForm],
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

    fixture = TestBed.createComponent(EmployeeForm);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
