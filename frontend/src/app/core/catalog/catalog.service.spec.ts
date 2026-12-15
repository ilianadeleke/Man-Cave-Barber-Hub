import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { FormControl } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { BarberService, ServiceRequest, positive, wholeNumber } from './catalog.models';
import { CatalogService } from './catalog.service';
import { SILENT_ERRORS, silentErrors } from '../errors/error.interceptor';

describe('CatalogService', () => {
  let service: CatalogService;
  let http: HttpTestingController;

  const haircut: BarberService = {
    serviceId: 's-1',
    name: 'Haircut',
    description: 'Clipper or scissors, wash included',
    category: 'HAIRCUT',
    durationMinutes: 45,
    price: 35,
    active: true,
  };

  const request: ServiceRequest = {
    name: 'Haircut',
    description: 'Clipper or scissors, wash included',
    category: 'HAIRCUT',
    durationMinutes: 45,
    price: 35,
    active: true,
    badge: null,
    priceFrom: false,
  };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(CatalogService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('gets every service, hidden ones included, from /api/v1/services/all', async () => {
    const result = firstValueFrom(service.getAllServices());
    const req = http.expectOne('/api/v1/services/all');
    expect(req.request.method).toBe('GET');
    req.flush([haircut]);

    expect(await result).toEqual([haircut]);
  });

  it('gets the active services from the public /api/v1/services list', async () => {
    const result = firstValueFrom(service.getActiveServices(silentErrors()));
    const req = http.expectOne('/api/v1/services');
    expect(req.request.method).toBe('GET');
    expect(req.request.context.get(SILENT_ERRORS)).toBe(true);
    req.flush([haircut]);

    expect(await result).toEqual([haircut]);
  });

  it('posts a new service', async () => {
    const result = firstValueFrom(service.addService(request));
    const req = http.expectOne('/api/v1/services');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(request);
    req.flush(haircut);

    expect(await result).toEqual(haircut);
  });

  it('puts the changes of a service', async () => {
    const result = firstValueFrom(service.updateService('s-1', request));
    const req = http.expectOne('/api/v1/services/s-1');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual(request);
    req.flush(haircut);

    expect(await result).toEqual(haircut);
  });

  it('deactivates a service with DELETE', async () => {
    const result = firstValueFrom(service.deactivateService('s-1'));
    const req = http.expectOne('/api/v1/services/s-1');
    expect(req.request.method).toBe('DELETE');
    req.flush(null, { status: 204, statusText: 'No Content' });

    await result;
  });
});

describe('catalog validators', () => {
  it('accepts only numbers greater than 0', () => {
    expect(positive(new FormControl(0))).toEqual({ positive: true });
    expect(positive(new FormControl(-5))).toEqual({ positive: true });
    expect(positive(new FormControl(0.01))).toBeNull();
    expect(positive(new FormControl(null))).toBeNull();
  });

  it('accepts only whole numbers', () => {
    expect(wholeNumber(new FormControl(30.5))).toEqual({ wholeNumber: true });
    expect(wholeNumber(new FormControl(30))).toBeNull();
    expect(wholeNumber(new FormControl(null))).toBeNull();
  });
});
