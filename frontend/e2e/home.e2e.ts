import { test, expect } from '@playwright/test';

const service = (o: Record<string, unknown>) => ({
  description: '',
  category: 'HAIRCUT',
  durationMinutes: 30,
  price: 35,
  active: true,
  badge: null,
  priceFrom: false,
  ...o,
});

const services = [
  service({ serviceId: 'haircut', name: 'Haircut' }),
  service({ serviceId: 'scissors', name: 'Scissors cut', price: 50, durationMinutes: 45 }),
  service({ serviceId: 'beard', name: 'Beard cut', category: 'BEARD', price: 30 }),
  service({ serviceId: 'kids', name: 'Kids cut', category: 'KIDS', price: 22.5, badge: 'Popular' }),
  service({ serviceId: 'combo', name: 'Haircut and Beard', category: 'PACKAGE', price: 50 }),
  service({ serviceId: 'colour', name: 'Colour', category: 'COLOUR', price: 60, priceFrom: true }),
];

const barbers = [
  {
    barberId: 'sofia',
    firstName: 'Sofia',
    lastName: 'Reyes',
    bio: 'Scissor cuts and longer styles.',
    profilePhotoUrl: null,
    serviceIds: ['scissors', 'haircut'],
  },
  {
    barberId: 'marcus',
    firstName: 'Marcus',
    lastName: 'Bell',
    bio: null,
    profilePhotoUrl: null,
    serviceIds: ['beard'],
  },
];

const day = (dayOfWeek: number, openTime: string | null, closeTime: string | null) => ({
  dayOfWeek,
  openTime,
  closeTime,
  closed: openTime === null,
});

const schedule = {
  weeklyHours: [
    ...[1, 2, 3, 4, 5].map((d) => day(d, '10:00:00', '19:00:00')),
    day(6, '10:00:00', '18:00:00'),
    day(7, null, null),
  ],
  closedDates: [],
};

test.beforeEach(async ({ page }) => {
  await page.route('**/api/v1/services', (route) => route.fulfill({ json: services }));
  await page.route('**/api/v1/shop-hours', (route) => route.fulfill({ json: schedule }));
  await page.route('**/api/v1/invoices/shop-info', (route) =>
    route.fulfill({
      json: {
        businessName: 'Man Cave Barber Studio',
        phone: '+15146042040',
        street: '3678 Ch. de Chambly',
        city: 'Longueuil',
        province: 'QC',
        postalCode: 'J4L 1N8',
      },
    }),
  );
  await page.route('**/api/v1/barbers/active', (route) => route.fulfill({ json: barbers }));
});

test('a visitor sees the shop, its services and hours, and Book now leads to log in', async ({
  page,
}) => {
  await page.goto('/');

  await expect(page.getByRole('heading', { level: 1 })).toContainText('Sharp cuts.');

  const cards = page.locator('app-home-services .card');
  await expect(cards).toHaveCount(6);
  await expect(cards.first()).toContainText('Kids cut');
  await expect(cards.first()).toContainText('Popular');
  await expect(cards.filter({ hasText: 'Colour' })).toContainText('from $60');
  await expect(page.getByRole('link', { name: 'See all 6 services' })).toHaveAttribute(
    'href',
    '/services',
  );

  await expect(page.locator('.hours th')).toHaveText(['Mon – Fri', 'Saturday', 'Sunday']);
  await expect(page.locator('.hours td')).toHaveText(['10:00 – 19:00', '10:00 – 18:00', 'Closed']);
  await expect(page.getByRole('link', { name: '(514) 604-2040' })).toHaveAttribute(
    'href',
    'tel:+15146042040',
  );

  const team = page.locator('app-home-barbers .card');
  await expect(team).toHaveCount(2);
  await expect(team.first()).toContainText('Marcus');
  await expect(team.last()).toContainText('Scissor cuts and longer styles.');
  await expect(team.last()).toContainText('Scissors cut');
  await expect(page.getByRole('link', { name: 'Meet the whole team' })).toHaveAttribute(
    'href',
    '/barbers',
  );
  await expect(page.locator('.soon')).toHaveCount(1);

  await page.locator('app-home-hero').getByRole('link', { name: 'Book now' }).click();
  await expect(page).toHaveURL(/\/login$/);
});

test('a customer books a service straight from the carousel', async ({ page }) => {
  await page.goto('/?testRole=CUSTOMER');

  await page.getByRole('link', { name: 'Book Kids cut' }).click();

  await expect(page).toHaveURL(/\/customer\/book\?serviceId=kids$/);
});

test('a customer starts a booking from a barber card', async ({ page }) => {
  await page.goto('/?testRole=CUSTOMER');

  await page.getByRole('link', { name: 'Book with Marcus' }).click();
  await expect(page).toHaveURL(/\/customer\/book\?barberId=marcus$/);

  await page.getByRole('radio', { name: /Beard cut/ }).check();
  await expect(page.getByRole('radio', { name: /Marcus Bell/ })).toBeChecked();
});

test('at most three barbers show at once and the arrows reach the others', async ({
  page,
  isMobile,
}) => {
  test.skip(isMobile, 'Phones show one card at a time.');
  const five = ['Ana', 'Ben', 'Cam', 'Dee', 'Eli'].map((firstName) => ({
    ...barbers[0],
    barberId: firstName,
    firstName,
  }));
  await page.route('**/api/v1/barbers/active', (route) => route.fulfill({ json: five }));
  await page.setViewportSize({ width: 1480, height: 900 });
  await page.goto('/');

  const cards = page.locator('app-home-barbers .card');
  await cards.first().scrollIntoViewIfNeeded();
  await expect(cards.nth(2)).toBeInViewport({ ratio: 0.9 });
  await expect(cards.nth(3)).not.toBeInViewport();

  await page.getByRole('button', { name: 'Next barbers' }).click();
  await expect(cards.nth(4)).toBeInViewport({ ratio: 0.9 });
});

test('the carousel arrows move between pages of services', async ({ page, isMobile }) => {
  test.skip(isMobile, 'Phones swipe the carousel; the arrows are hidden.');
  await page.goto('/');

  const previous = page.getByRole('button', { name: 'Previous services' });
  const next = page.getByRole('button', { name: 'Next services' });
  await expect(next).toBeVisible();
  await expect(previous).toBeHidden();

  await next.click();

  await expect(previous).toBeVisible();
  await expect(page.locator('app-home-services .card').last()).toBeInViewport();
});

test('the rest of the page still works when the services fail to load', async ({ page }) => {
  await page.route('**/api/v1/services', (route) => route.fulfill({ status: 503 }));
  await page.goto('/');

  await expect(page.getByText("We couldn't load the services right now.")).toBeVisible();
  await expect(page.locator('.hours tr')).toHaveCount(3);

  await page.unroute('**/api/v1/services');
  await page.route('**/api/v1/services', (route) => route.fulfill({ json: services }));
  await page.getByRole('button', { name: 'Try again' }).click();

  await expect(page.locator('app-home-services .card')).toHaveCount(6);
});

test('the home page shows the address saved in the settings', async ({ page }) => {
  await page.route('**/api/v1/invoices/shop-info', (route) =>
    route.fulfill({
      json: {
        businessName: 'Man Cave Barber Studio',
        phone: '+14385550199',
        street: '10 Rue Principale',
        city: 'Brossard',
        province: 'QC',
        postalCode: 'J4W 1A1',
      },
    }),
  );
  await page.goto('/');

  await expect(page.getByRole('heading', { name: 'Come see us in Brossard' })).toBeVisible();
  await expect(page.locator('address')).toContainText('Brossard, QC J4W 1A1');
  await expect(page.locator('app-footer')).toContainText('10 Rue Principale, Brossard');
  await expect(page.locator('app-footer')).toContainText('(438) 555-0199');
  await expect(page.getByRole('link', { name: /Open in Google Maps/ })).toHaveAttribute(
    'href',
    /10%20Rue%20Principale/,
  );

  await page.getByRole('button', { name: 'Passer au français' }).click();
  await expect(page.locator('address')).toContainText('Brossard (Québec) J4W 1A1');
});

test('the home page switches to French', async ({ page }) => {
  await page.goto('/');

  await page.getByRole('button', { name: 'Passer au français' }).click();

  await expect(page.getByRole('heading', { level: 1 })).toContainText('Des coupes nettes.');
  await expect(page.getByRole('link', { name: 'Voir les 6 services' })).toBeVisible();
  await expect(page.locator('.hours tr').first()).toContainText('10 h 00 – 19 h 00');
});

for (const language of ['en', 'fr'] as const) {
  test(`home and account pages fit the viewport (${language})`, async ({ page, isMobile }) => {
    if (isMobile) await page.setViewportSize({ width: 375, height: 667 });
    await page.addInitScript((lang) => localStorage.setItem('mcbh.language', lang), language);

    for (const path of ['/', '/login', '/signup']) {
      await page.goto(path);
      await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
      await expect(page.locator('html')).toHaveAttribute('lang', language);
      await expect(page.locator('app-footer')).toBeVisible();
      await page.evaluate(async () => {
        await document.fonts.ready;
      });
      await expect
        .poll(
          () =>
            page.evaluate(() => {
              const viewport = document.documentElement.clientWidth;
              return (
                Math.max(document.documentElement.scrollWidth, document.body.scrollWidth) - viewport
              );
            }),
          { message: `${path} must not overflow horizontally (${language})` },
        )
        .toBeLessThanOrEqual(1);
    }
  });
}
