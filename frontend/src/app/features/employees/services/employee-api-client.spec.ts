import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import { SILENT_ERRORS } from '../../../core/errors/error.interceptor';
import { BarberResponseDTO } from '../models/barber-response.dto';
import { EmployeeFormDTO } from '../models/employee-form.dto';
import { ActiveBarber, EmployeeApiClient } from './employee-api-client';

const URL = '/api/v1/barbers';
const request: EmployeeFormDTO = {
  firstName: 'Marco',
  lastName: 'Test',
  email: 'marco@example.com',
  phoneNumber: '5145550100',
  role: 'BARBER',
  barberPercentage: 60,
  shopPercentage: 40,
  barberStatus: 'ACTIVE',
  bio: null,
  profilePhotoUrl: null,
  serviceIds: ['haircut'],
};
const employee: BarberResponseDTO = { ...request, barberId: 'barber-1' };
const activeBarber: ActiveBarber = {
  barberId: employee.barberId,
  firstName: employee.firstName,
  lastName: employee.lastName,
  bio: employee.bio,
  profilePhotoUrl: employee.profilePhotoUrl,
  serviceIds: employee.serviceIds,
};

describe('EmployeeApiClient', () => {
  let api: EmployeeApiClient;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(EmployeeApiClient);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('loads private staff records with local error handling', async () => {
    const result = firstValueFrom(api.getBarbers());
    const req = http.expectOne({ method: 'GET', url: URL });
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush([employee]);
    expect(await result).toEqual([employee]);
  });

  it('loads active barbers without a filter for the public home page', async () => {
    const result = firstValueFrom(api.getActiveBarbers());
    const req = http.expectOne({ method: 'GET', url: `${URL}/active` });
    expect(req.request.params.keys()).toEqual([]);
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush([activeBarber]);
    expect(await result).toEqual([activeBarber]);
  });

  it('preserves the requested service filter for booking', async () => {
    const result = firstValueFrom(api.getActiveBarbers('haircut'));
    const req = http.expectOne({ method: 'GET', url: `${URL}/active?serviceId=haircut` });
    expect(req.request.params.get('serviceId')).toBe('haircut');
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush([activeBarber]);
    expect(await result).toEqual([activeBarber]);
  });

  it('loads catalog services through the shared catalog client', async () => {
    const result = firstValueFrom(api.getServices());
    const req = http.expectOne({ method: 'GET', url: '/api/v1/services' });
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    const services = [{ serviceId: 'haircut', name: 'Haircut', active: true }];
    req.flush(services);
    expect(await result).toEqual(services);
  });

  it('updates the existing barber and preserves local form error handling', async () => {
    const result = firstValueFrom(api.updateBarber(employee.barberId, request));
    const req = http.expectOne({ method: 'PUT', url: `${URL}/${employee.barberId}` });
    expect(req.request.body).toEqual(request);
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush(employee);
    expect(await result).toEqual(employee);
  });

  it('loads the upcoming appointment preview with local error handling', async () => {
    const result = firstValueFrom(api.previewDeactivation(employee.barberId));
    const req = http.expectOne({
      method: 'GET',
      url: `${URL}/${employee.barberId}/deactivation-preview`,
    });
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush({ upcomingAppointments: 2 });
    expect(await result).toEqual({ upcomingAppointments: 2 });
  });

  it.each([false, true])('sends explicit deactivation confirmation %s', async (confirm) => {
    const result = firstValueFrom(api.deactivateBarber(employee.barberId, confirm));
    const req = http.expectOne({
      method: 'DELETE',
      url: `${URL}/${employee.barberId}?confirmUpcoming=${confirm}`,
    });
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    const inactive = { ...employee, barberStatus: 'INACTIVE' };
    req.flush(inactive);
    expect(await result).toEqual(inactive);
  });

  it('creates a barber using the existing account provisioning endpoint', async () => {
    const result = firstValueFrom(api.addBarber(request));
    const req = http.expectOne({ method: 'POST', url: URL });
    expect(req.request.body).toEqual(request);
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush(employee);
    expect(await result).toEqual(employee);
  });

  it('uploads a multipart image with local error handling', async () => {
    const file = new File(['bytes'], 'photo.webp', { type: 'image/webp' });
    const result = firstValueFrom(api.uploadPhoto(employee.barberId, file));
    const req = http.expectOne({ method: 'PUT', url: `${URL}/barber-1/photo` });
    expect(req.request.body.get('file')).toBe(file);
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush(employee);
    expect(await result).toEqual(employee);
  });

  it('removes a photo without deactivating the barber', async () => {
    const result = firstValueFrom(api.removePhoto(employee.barberId));
    const req = http.expectOne({ method: 'DELETE', url: `${URL}/barber-1/photo` });
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush(employee);
    expect(await result).toEqual(employee);
  });
});
