import { BarberService } from '../../core/catalog/catalog.models';
import { orderForHome } from './service-order';

const service = (name: string, badge: string | null = null): BarberService => ({
  serviceId: name,
  name,
  description: '',
  category: 'HAIRCUT',
  durationMinutes: 30,
  price: 35,
  active: true,
  badge,
  priceFrom: false,
});

describe('orderForHome', () => {
  it('puts services with a badge first and keeps the API order inside each group', () => {
    const ordered = orderForHome([
      service('A'),
      service('B', 'Popular'),
      service('C'),
      service('D', 'New'),
    ]);

    expect(ordered.map((s) => s.name)).toEqual(['B', 'D', 'A', 'C']);
  });

  it('does not change the list it receives', () => {
    const services = [service('A'), service('B', 'Popular')];
    orderForHome(services);

    expect(services.map((s) => s.name)).toEqual(['A', 'B']);
  });
});
