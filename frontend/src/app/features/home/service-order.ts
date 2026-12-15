import { BarberService } from '../../core/catalog/catalog.models';

// Badged services first. Later: sort by bookings or by an order the admin sets.
export function orderForHome(services: readonly BarberService[]): BarberService[] {
  return [...services].sort((a, b) => Number(!!b.badge) - Number(!!a.badge));
}
