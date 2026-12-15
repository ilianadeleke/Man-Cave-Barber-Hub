import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { EmployeeForm } from './employee-form';
import { BarberResponseDTO } from '../models/barber-response.dto';

const URL = '/api/v1/barbers';
const employee: BarberResponseDTO = {
  barberId: 'barber-1',
  firstName: 'Marco',
  lastName: 'Test',
  email: 'marco@example.com',
  phoneNumber: '+15145550100',
  barberPercentage: 60,
  shopPercentage: 40,
  barberStatus: 'ACTIVE',
  bio: 'Fades',
  profilePhotoUrl: null,
  serviceIds: ['haircut'],
};
const catalog = [
  { serviceId: 'haircut', name: 'Haircut', active: true },
  { serviceId: 'beard', name: 'Beard', active: true },
];

describe('EmployeeForm', () => {
  let fixture: ComponentFixture<EmployeeForm>;
  let component: EmployeeForm;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EmployeeForm],
      providers: [provideTranslateService(), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(EmployeeForm);
    component = fixture.componentInstance;
  });

  afterEach(() => http.verify());

  function load(existing: BarberResponseDTO | null = employee, options = catalog): void {
    fixture.componentRef.setInput('employee', existing);
    fixture.detectChanges();
    http.expectOne('/api/v1/services').flush(options);
    fixture.detectChanges();
  }

  it('prepopulates all editable fields and saves changes without creating an account', () => {
    load();
    expect(component.form.getRawValue()).toEqual({
      firstName: 'Marco',
      lastName: 'Test',
      email: employee.email,
      phoneNumber: employee.phoneNumber,
      barberPercentage: 60,
      bio: 'Fades',
      profilePhotoUrl: '',
      serviceIds: ['haircut'],
    });
    expect(component.shopShare.value).toBe(40);
    component.form.patchValue({ firstName: 'Marc', barberPercentage: 65.5, serviceIds: ['beard'] });
    const saved = vi.fn();
    component.employeeUpdated.subscribe(saved);
    component.submit();
    const req = http.expectOne({ method: 'PUT', url: `${URL}/barber-1` });
    expect(req.request.body).toEqual({
      firstName: 'Marc',
      lastName: 'Test',
      email: employee.email,
      phoneNumber: employee.phoneNumber,
      role: 'BARBER',
      barberPercentage: 65.5,
      shopPercentage: 34.5,
      barberStatus: 'ACTIVE',
      bio: 'Fades',
      profilePhotoUrl: null,
      serviceIds: ['beard'],
    });
    const updated = { ...employee, ...req.request.body };
    req.flush(updated);
    expect(saved).toHaveBeenCalledWith(updated);
    expect(component.submitting()).toBe(false);
    http.expectNone({ method: 'POST', url: URL });
  });

  it('preserves an inactive profile status during editing', () => {
    load({ ...employee, barberStatus: 'INACTIVE' });
    component.submit();
    const req = http.expectOne({ method: 'PUT', url: `${URL}/barber-1` });
    expect(req.request.body.barberStatus).toBe('INACTIVE');
    req.flush({ ...employee, barberStatus: 'INACTIVE' });
  });

  it('does not send invalid commissions or empty service selections', () => {
    load();
    for (const rate of [-1, 101, 20.123, null]) {
      component.form.controls.barberPercentage.setValue(rate);
      component.submit();
      http.expectNone(`${URL}/barber-1`);
    }
    component.form.controls.barberPercentage.setValue(60);
    component.form.controls.serviceIds.setValue([]);
    component.submit();
    http.expectNone(`${URL}/barber-1`);
  });

  it('requires explicit removal of unavailable services before saving', () => {
    load({ ...employee, serviceIds: ['haircut', 'missing'] });
    expect(component.hasUnavailableServices).toBe(true);
    component.submit();
    http.expectNone(`${URL}/barber-1`);
    component.form.controls.serviceIds.setValue(['haircut']);
    expect(component.hasUnavailableServices).toBe(false);
    component.submit();
    http.expectOne({ method: 'PUT', url: `${URL}/barber-1` }).flush(employee);
  });

  it('keeps edits and allows retry after a server failure', () => {
    load();
    component.form.controls.firstName.setValue('Marc');
    component.submit();
    http.expectOne(`${URL}/barber-1`).flush(null, { status: 503, statusText: 'Unavailable' });
    expect(component.form.controls.firstName.value).toBe('Marc');
    expect(component.getErrorMessage()).toBe('employees.error');
    expect(component.needsReview()).toBe(false);
    component.submit();
    http.expectOne(`${URL}/barber-1`).flush({ ...employee, firstName: 'Marc' });
  });

  it('retains the original add-barber workflow', () => {
    load(null);
    component.form.patchValue({
      firstName: 'Marco',
      lastName: 'Test',
      email: employee.email,
      phoneNumber: employee.phoneNumber,
      serviceIds: ['haircut'],
    });
    const added = vi.fn();
    component.employeeAdded.subscribe(added);
    component.submit();
    const req = http.expectOne({ method: 'POST', url: URL });
    expect(req.request.body.shopPercentage).toBe(40);
    req.flush({ ...employee, invitationRequested: true });
    expect(added).toHaveBeenCalledWith({ ...employee, invitationRequested: true });
  });
});
