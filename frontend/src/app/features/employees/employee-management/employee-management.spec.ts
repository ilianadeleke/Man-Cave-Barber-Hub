import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideTranslateService } from '@ngx-translate/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { EmployeeManagement } from './employee-management';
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
  bio: null,
  profilePhotoUrl: null,
  serviceIds: ['haircut'],
};
const previewUrl = `${URL}/barber-1/deactivation-preview`;

describe('EmployeeManagement', () => {
  let component: EmployeeManagement;
  let fixture: ComponentFixture<EmployeeManagement>;
  let http: HttpTestingController;
  let dialog: HTMLDialogElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [EmployeeManagement],
      providers: [provideTranslateService(), provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(EmployeeManagement);
    component = fixture.componentInstance;
    fixture.detectChanges();
    http.expectOne(URL).flush([employee]);
    fixture.detectChanges();
    dialog = fixture.nativeElement.querySelector('.deactivate-dialog');
    dialog.showModal = vi.fn();
    dialog.close = vi.fn();
  });
  afterEach(() => http.verify());

  function preview(count: number): void {
    component.openDeactivate(employee, dialog);
    http.expectOne(previewUrl).flush({ upcomingAppointments: count });
    fixture.detectChanges();
  }

  it('does not deactivate until the admin confirms', () => {
    preview(2);
    expect(component.upcoming()).toBe(2);
    expect(fixture.nativeElement.textContent).toContain('employees.upcomingWarning');
    component.closeDeactivate(dialog);
    expect(component.removing()).toBeNull();
    http.expectNone((req) => req.method === 'DELETE');
    expect(component.employees()).toEqual([employee]);
  });

  it('soft-deactivates while retaining the employee row and ID', () => {
    preview(0);
    component.confirmDeactivate(dialog);
    const req = http.expectOne({ method: 'DELETE', url: `${URL}/barber-1?confirmUpcoming=false` });
    const inactive = { ...employee, barberStatus: 'INACTIVE' };
    req.flush(inactive);
    expect(component.employees()).toEqual([inactive]);
    expect(component.updateNotice()).toBe('employees.deactivated');
    expect(component.removing()).toBeNull();
  });

  it('refreshes the preview when upcoming appointments appear before deactivation', () => {
    preview(0);
    component.confirmDeactivate(dialog);
    http.expectOne(`${URL}/barber-1?confirmUpcoming=false`).flush(null, {
      status: 409,
      statusText: 'Conflict',
    });
    http.expectOne(previewUrl).flush({ upcomingAppointments: 3 });
    expect(component.upcoming()).toBe(3);
    expect(component.employees()).toEqual([employee]);
    component.confirmDeactivate(dialog);
    http.expectOne({ method: 'DELETE', url: `${URL}/barber-1?confirmUpcoming=true` }).flush({
      ...employee,
      barberStatus: 'INACTIVE',
    });
    expect(component.employees()[0].barberStatus).toBe('INACTIVE');
  });

  it('requires a successful preview and allows retry', () => {
    component.openDeactivate(employee, dialog);
    http.expectOne(previewUrl).flush(null, { status: 503, statusText: 'Unavailable' });
    expect(component.deactivateError()).toBe(true);
    component.confirmDeactivate(dialog);
    http.expectNone((req) => req.method === 'DELETE');
    component.previewDeactivation();
    http.expectOne(previewUrl).flush({ upcomingAppointments: 0 });
    expect(component.upcoming()).toBe(0);
    expect(component.deactivateError()).toBe(false);
  });

  it('retains the row and warning if deactivation fails', () => {
    preview(2);
    component.confirmDeactivate(dialog);
    http.expectOne(`${URL}/barber-1?confirmUpcoming=true`).flush(null, {
      status: 500,
      statusText: 'Error',
    });
    expect(component.employees()).toEqual([employee]);
    expect(component.deactivateError()).toBe(true);
    expect(component.upcoming()).toBe(2);
  });
});
