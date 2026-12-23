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

  it('blocks submission until the catalog loads and after a catalog failure', () => {
    fixture.componentRef.setInput('employee', employee);
    fixture.detectChanges();
    const request = http.expectOne('/api/v1/services');
    expect(component.catalogLoading()).toBe(true);
    component.submit();
    http.expectNone(`${URL}/barber-1`);
    request.flush(null, { status: 503, statusText: 'Unavailable' });
    expect(component.catalogLoading()).toBe(false);
    expect(component.catalogError()).toBe(true);
    component.submit();
    http.expectNone(`${URL}/barber-1`);
  });

  it('toggles services without duplicates and exposes the required field error', () => {
    load();
    const checkbox = document.createElement('input');
    checkbox.type = 'checkbox';
    const toggle = (id: string) => {
      checkbox.onchange = (event) => component.toggleService(id, event);
      checkbox.dispatchEvent(new Event('change'));
    };
    checkbox.checked = true;
    toggle('beard');
    toggle('beard');
    expect(component.form.controls.serviceIds.value).toEqual(['haircut', 'beard']);
    checkbox.checked = false;
    toggle('haircut');
    toggle('beard');
    expect(component.form.controls.serviceIds.value).toEqual([]);
    expect(component.form.controls.serviceIds.touched).toBe(true);
    expect(component.servicesError).toEqual({ key: 'validation.required' });
  });

  it('places backend field errors and displays non-field validation errors', () => {
    load();
    component.submit();
    http
      .expectOne(`${URL}/barber-1`)
      .flush(
        { fieldErrors: { email: 'Email already used' } },
        { status: 409, statusText: 'Conflict' },
      );
    expect(component.form.controls.email.errors).toEqual({ server: 'Email already used' });
    expect(component.form.controls.email.touched).toBe(true);
    expect(component.error()).toBe('');
    component.form.controls.email.setValue('other@example.com');
    component.submit();
    http.expectOne(`${URL}/barber-1`).flush(null, { status: 409, statusText: 'Conflict' });
    expect(component.getErrorMessage()).toBe('employees.duplicate');
    component.submit();
    http.expectOne(`${URL}/barber-1`).flush(null, { status: 422, statusText: 'Invalid' });
    expect(component.getErrorMessage()).toBe('employees.required');
  });

  it('prevents duplicate account creation when a creation request fails ambiguously', () => {
    load(null);
    component.form.patchValue({
      firstName: 'Marco',
      lastName: 'Test',
      email: employee.email,
      phoneNumber: employee.phoneNumber,
      serviceIds: ['haircut'],
    });
    component.submit();
    const request = http.expectOne({ method: 'POST', url: URL });
    expect(component.submitting()).toBe(true);
    component.submit();
    http.expectNone({ method: 'POST', url: URL });
    request.flush(null, { status: 503, statusText: 'Unavailable' });
    expect(component.submitting()).toBe(false);
    expect(component.needsReview()).toBe(true);
    expect(component.getErrorMessage()).toBe('employees.reviewRequired');
    component.submit();
    http.expectNone({ method: 'POST', url: URL });
  });

  it('normalizes edited values and ignores duplicate saves while pending', () => {
    load();
    component.form.patchValue({
      firstName: ' Marco ',
      lastName: ' Test ',
      email: 'MARCO@example.com',
      bio: '   ',
    });
    component.submit();
    const request = http.expectOne({ method: 'PUT', url: `${URL}/barber-1` });
    expect(request.request.body).toMatchObject({
      firstName: 'Marco',
      lastName: 'Test',
      email: 'marco@example.com',
      bio: null,
      profilePhotoUrl: null,
    });
    component.submit();
    http.expectNone(`${URL}/barber-1`);
    request.flush(employee);
    expect(component.getErrorMessage()).toBe('');
  });

  it('uploads the selected photo only after the new account is created', () => {
    load(null);
    component.form.patchValue({
      firstName: 'Marco',
      lastName: 'Test',
      email: employee.email,
      phoneNumber: employee.phoneNumber,
      serviceIds: ['haircut'],
    });
    const file = new File(['image data'], 'photo.png', { type: 'image/png' });
    component.photoPicker()!.selection.set(file);
    const added = vi.fn();
    component.employeeAdded.subscribe(added);
    component.submit();
    http.expectOne({ method: 'POST', url: URL }).flush({ ...employee, invitationRequested: true });
    const upload = http.expectOne({ method: 'PUT', url: `${URL}/barber-1/photo` });
    expect(upload.request.body.get('file')).toBe(file);
    expect(component.submitting()).toBe(true);
    const photo = { ...employee, profilePhotoUrl: 'https://example.com/new.png' };
    upload.flush(photo);
    expect(added).toHaveBeenCalledWith({ ...photo, invitationRequested: true });
    expect(component.submitting()).toBe(false);
  });

  it('removes a photo after the profile is saved', () => {
    load({ ...employee, profilePhotoUrl: 'https://example.com/old.png' });
    component.photoPicker()!.remove();
    const updated = vi.fn();
    component.employeeUpdated.subscribe(updated);
    component.submit();
    http.expectOne({ method: 'PUT', url: `${URL}/barber-1` }).flush(employee);
    http.expectOne({ method: 'DELETE', url: `${URL}/barber-1/photo` }).flush(employee);
    expect(updated).toHaveBeenCalled();
  });

  it('reports a failed photo change without duplicating an already created account', () => {
    load(null);
    component.form.patchValue({
      firstName: 'Marco',
      lastName: 'Test',
      email: employee.email,
      phoneNumber: employee.phoneNumber,
      serviceIds: ['haircut'],
    });
    component.photoPicker()!.selection.set(new File(['x'], 'photo.png', { type: 'image/png' }));
    const added = vi.fn();
    const failed = vi.fn();
    component.employeeAdded.subscribe(added);
    component.photoSaveFailed.subscribe(failed);
    component.submit();
    http.expectOne({ method: 'POST', url: URL }).flush(employee);
    http.expectOne({ method: 'PUT', url: `${URL}/barber-1/photo` }).flush(null, {
      status: 503,
      statusText: 'Unavailable',
    });
    expect(added).toHaveBeenCalledWith(employee);
    expect(failed).toHaveBeenCalledOnce();
    expect(component.submitting()).toBe(false);
    http.expectNone({ method: 'POST', url: URL });
  });

  it('blocks saving when the photo selection is invalid', () => {
    load();
    component.photoPicker()!.error.set('images.invalidType');
    component.submit();
    http.expectNone({ method: 'PUT', url: `${URL}/barber-1` });
  });
});
