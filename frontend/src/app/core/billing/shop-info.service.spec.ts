import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { SILENT_ERRORS } from '../errors/error.interceptor';
import { ShopInfo, ShopInfoService } from './shop-info.service';

const URL = '/api/v1/invoices/shop-info';

const shop: ShopInfo = {
  businessName: 'Man Cave Barber Studio',
  phone: '+15146042040',
  street: '3678 Ch. de Chambly',
  city: 'Longueuil',
  province: 'QC',
  postalCode: 'J4L 1N8',
};

describe('ShopInfoService', () => {
  let service: ShopInfoService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ShopInfoService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('gives the address, phone and map link once loaded', () => {
    service.load();
    expect(service.loading()).toBe(true);
    http.expectOne(URL).flush(shop);

    expect(service.loading()).toBe(false);
    expect(service.info()).toEqual(shop);
    expect(service.phone()).toEqual({
      key: 'shop.phone',
      params: { area: '514', exchange: '604', line: '2040' },
    });
    expect(service.mapUrl()).toBe(
      'https://www.google.com/maps/search/?api=1&query=3678%20Ch.%20de%20Chambly%2C%20Longueuil%2C%20QC%20J4L%201N8',
    );
  });

  it('shows numbers from other countries as they are', () => {
    service.set({ ...shop, phone: '+33123456789' });
    expect(service.phone()).toEqual({
      key: 'shop.phoneOther',
      params: { number: '+33123456789' },
    });
  });

  it('stays empty without a toast when the request fails', () => {
    service.load();
    const request = http.expectOne(URL);
    expect(request.request.context.get(SILENT_ERRORS)).toBe(true);
    request.flush(null, { status: 503, statusText: 'Service Unavailable' });

    expect(service.loading()).toBe(false);
    expect(service.info()).toBeNull();
    expect(service.phone()).toBeNull();
    expect(service.mapUrl()).toBeNull();
  });
});
