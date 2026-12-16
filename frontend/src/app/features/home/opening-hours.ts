import { ShopDay } from '../admin/settings/business-hours/shop-hours.service';

export interface OpeningHoursRow {
  fromDay: number;
  toDay: number;
  hours: string | null;
}

export function formatShopTime(time: string, language: string): string {
  const [hours, minutes] = time.split(':');
  return language === 'fr' ? `${Number(hours)} h ${minutes}` : `${hours}:${minutes}`;
}

export function groupOpeningHours(days: ShopDay[], language: string): OpeningHoursRow[] {
  const rows: OpeningHoursRow[] = [];
  const sorted = [...days].sort((a, b) => a.dayOfWeek - b.dayOfWeek);

  for (const day of sorted) {
    const hours =
      day.closed || !day.openTime || !day.closeTime
        ? null
        : `${formatShopTime(day.openTime, language)} – ${formatShopTime(day.closeTime, language)}`;
    const last = rows.at(-1);
    if (last && last.hours === hours && last.toDay === day.dayOfWeek - 1) {
      last.toDay = day.dayOfWeek;
    } else {
      rows.push({ fromDay: day.dayOfWeek, toDay: day.dayOfWeek, hours });
    }
  }
  return rows;
}
