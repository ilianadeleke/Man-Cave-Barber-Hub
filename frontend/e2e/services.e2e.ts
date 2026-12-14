import { test, expect } from '@playwright/test';

const service = (o: Record<string, unknown>) => ({
  description: '',
  category: 'HAIRCUT',
  durationMinutes: 45,
  active: true,
  badge: null,
  priceFrom: false,
  ...o,
});

const services = [
  service({
    serviceId: 'haircut',
    name: 'Haircut',
    description: 'Clipper or scissors, wash included',
    price: 35,
    badge: 'Popular',
  }),
  service({
    serviceId: 'senior',
    name: 'Senior cut',
    description: '65 and over',
    price: 25,
    durationMinutes: 30,
  }),
  service({
    serviceId: 'beard',
    name: 'Beard cut',
    description: 'Trim, line-up and hot towel',
    category: 'BEARD',
    price: 30,
  }),
  service({
    serviceId: 'colour',
    name: 'Colour treatment',
    description: 'Price set at consultation',
    category: 'COLOUR',
    price: 60,
    priceFrom: true,
  }),
];

test.beforeEach(async ({ page }) => {
  await page.route('**/api/v1/services', (route) => route.fulfill({ json: services }));
  await page.route('**/api/v1/invoices/tax-rates', (route) =>
    route.fulfill({ json: { gstRate: 5, qstRate: 9.975 } }),
  );
  await page.route('**/api/v1/barbers/active', (route) => route.fulfill({ json: [] }));
});

test('customer browses, filters and searches services, then books one', async ({ page }) => {
  // Runs first against a cold `ng serve`, which can take most of the default 30 s on Windows.
  test.slow();

  await page.goto('/services?testRole=CUSTOMER');
  const cards = page.locator('.service-card');

  // Every active service, with its badge, price, starting price and the admin's tax rates.
  await expect(page.getByRole('heading', { name: 'Find your cut.' })).toBeVisible();
  await expect(cards).toHaveCount(4);
  await expect(cards.first()).toContainText('Popular');
  await expect(cards.first()).toContainText('$35');
  await expect(cards.filter({ hasText: 'Colour treatment' })).toContainText('from $60');
  await expect(page.getByText('Prices before tax (GST 5% + QST 9.975%).')).toBeVisible();

  // A tab shows its category; an empty category says it is coming soon.
  await page.getByRole('tab', { name: /Haircuts/ }).click();
  await expect(cards).toHaveCount(2);
  await page.getByRole('tab', { name: /Shaves/ }).click();
  await expect(page.getByText('Shaves: coming soon')).toBeVisible();

  // Search looks in names and descriptions.
  await page.getByRole('tab', { name: /All/ }).click();
  await page.getByLabel('Search a service').fill('hot towel');
  await expect(cards).toHaveCount(1);
  await expect(cards).toContainText('Beard cut');

  // Book opens the booking page with the service.
  await page.getByRole('link', { name: 'Book Beard cut' }).click();
  await expect(page).toHaveURL(/\/book\?serviceId=beard$/);
});

test('the page still works when the tax rates are not saved yet', async ({ page }) => {
  await page.route('**/api/v1/invoices/tax-rates', (route) => route.fulfill({ status: 204 }));

  await page.goto('/services');

  await expect(page.locator('.service-card')).toHaveCount(4);
  await expect(page.getByText('Prices before tax.')).toBeVisible();
});

test('an admin sees the services without a Book button', async ({ page }) => {
  await page.goto('/services?testRole=ADMIN');

  await expect(page.locator('.service-card')).toHaveCount(4);
  await expect(page.getByRole('link', { name: /^Book / })).toHaveCount(0);
});
