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
    const dialogs = (fixture.nativeElement as HTMLElement).querySelectorAll('dialog');
    for (const element of dialogs) {
      element.showModal = vi.fn();
      element.close = vi.fn();
    }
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
    expect(component.activeCount()).toBe(0);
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

  it('keeps existing employees after loading fails and clears the error on reload', () => {
    component.loadEmployees();
    expect(component.loading()).toBe(true);
    http.expectOne(URL).flush(null, { status: 503, statusText: 'Unavailable' });
    expect(component.loading()).toBe(false);
    expect(component.error()).toBe(true);
    expect(component.employees()).toEqual([employee]);
    component.loadEmployees();
    expect(component.error()).toBe(false);
    http.expectOne(URL).flush([]);
    expect(component.employees()).toEqual([]);
    expect(component.loading()).toBe(false);
  });

  it('opens and closes the creation form and reloads after an employee is added', () => {
    component.success.set(true);
    component.updateNotice.set('employees.updated');
    component.openForm();
    expect(component.showForm()).toBe(true);
    expect(component.success()).toBe(false);
    expect(component.updateNotice()).toBeNull();
    component.closeForm();
    expect(component.showForm()).toBe(false);
    component.onEmployeeAdded({ ...employee, invitationRequested: true });
    expect(component.success()).toBe(true);
    expect(component.invitationRequested()).toBe(true);
    http.expectOne(URL).flush([employee]);
    component.onEmployeeAdded({ ...employee, invitationRequested: false });
    expect(component.invitationRequested()).toBe(false);
    http.expectOne(URL).flush([employee]);
  });

  it('opens editing and replaces only the updated employee', () => {
    const other = { ...employee, barberId: 'barber-2', firstName: 'Alex' };
    component.employees.set([employee, other]);
    const editDialog: HTMLDialogElement = fixture.nativeElement.querySelector(
      'dialog[aria-labelledby="edit-employee-form-title"]',
    );
    editDialog.showModal = vi.fn();
    editDialog.close = vi.fn();
    component.success.set(true);
    component.openEdit(employee, editDialog);
    expect(component.editing()).toEqual(employee);
    expect(component.success()).toBe(false);
    fixture.detectChanges();
    http
      .expectOne('/api/v1/services')
      .flush([{ serviceId: 'haircut', name: 'Haircut', active: true }]);
    const updated = { ...employee, firstName: 'Marc' };
    component.onEmployeeUpdated(updated, editDialog);
    expect(component.employees()).toEqual([updated, other]);
    expect(component.editing()).toBeNull();
    expect(component.updateNotice()).toBe('employees.updated');
    expect(editDialog.close).toHaveBeenCalled();
  });

  it('ignores stale preview success and failure after cancelling or opening another preview', () => {
    component.openDeactivate(employee, dialog);
    const stale = http.expectOne(previewUrl);
    component.closeDeactivate(dialog);
    stale.flush({ upcomingAppointments: 4 });
    expect(component.upcoming()).toBeNull();
    component.openDeactivate(employee, dialog);
    const staleFailure = http.expectOne(previewUrl);
    component.previewDeactivation();
    const current = http.expectOne(previewUrl);
    current.flush({ upcomingAppointments: 2 });
    staleFailure.flush(null, { status: 500, statusText: 'Error' });
    expect(component.upcoming()).toBe(2);
    expect(component.previewLoading()).toBe(false);
    expect(component.deactivateError()).toBe(false);
  });

  it('rejects repeated confirmation and cancellation while deactivation is pending', () => {
    component.previewDeactivation();
    component.confirmDeactivate(dialog);
    http.expectNone(previewUrl);
    http.expectNone((req) => req.method === 'DELETE');
    preview(0);
    component.confirmDeactivate(dialog);
    const request = http.expectOne({
      method: 'DELETE',
      url: `${URL}/barber-1?confirmUpcoming=false`,
    });
    expect(component.deactivating()).toBe(true);
    component.confirmDeactivate(dialog);
    http.expectNone((req) => req.method === 'DELETE');
    const event = new Event('cancel', { cancelable: true });
    component.closeDeactivate(dialog, event);
    expect(event.defaultPrevented).toBe(true);
    expect(component.removing()).toEqual(employee);
    request.flush({ ...employee, barberStatus: 'INACTIVE' });
    expect(component.deactivating()).toBe(false);
    expect(component.removing()).toBeNull();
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
      (element) => element.textContent.trim(),
    );
    expect(counts).toEqual(['2', '1', '1']);
  });
});
