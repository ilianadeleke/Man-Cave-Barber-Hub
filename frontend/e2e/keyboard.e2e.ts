import { test, expect, Locator, Page } from '@playwright/test';

test.use({ timezoneId: 'America/Toronto' });
test.skip(({ isMobile }) => isMobile, 'Keyboard-only use is checked on desktop');

const haircut = {
  serviceId: 'haircut',
  name: 'Haircut',
  description: 'Clipper or scissors, wash included',
  category: 'HAIRCUT',
  durationMinutes: 30,
  price: 35,
  active: true,
  badge: null,
  priceFrom: false,
};
const sam = {
  barberId: 'barber-sam',
  firstName: 'Sam',
  lastName: 'Fade',
  bio: null,
  profilePhotoUrl: null,
  serviceIds: [haircut.serviceId],
};

async function mockApis(page: Page): Promise<void> {
  await page.clock.setFixedTime(new Date('2027-01-04T08:00:00-05:00'));
  await page.route('**/api/v1/services', (route) => route.fulfill({ json: [haircut] }));
  await page.route('**/api/v1/services/all', (route) => route.fulfill({ json: [haircut] }));
  await page.route('**/api/v1/invoices/tax-rates', (route) => route.fulfill({ status: 204 }));
  await page.route('**/api/v1/barbers/active*', (route) => route.fulfill({ json: [sam] }));
  await page.route('**/api/v1/appointments/slots*', (route) =>
    route.fulfill({
      json: {
        date: '2027-01-04',
        serviceId: haircut.serviceId,
        serviceName: 'Haircut',
        durationMinutes: 30,
        slots: [],
      },
    }),
  );
}

async function tabTo(page: Page, target: Locator, limit = 60): Promise<void> {
  for (let i = 0; i < limit; i++) {
    await page.keyboard.press('Tab');
    if (await target.evaluate((el) => el === document.activeElement)) return;
  }
  throw new Error(`Tab never reached ${target}`);
}

test('Skip to content is the first Tab stop and Enter moves focus past the header', async ({
  page,
}) => {
  test.slow();
  await mockApis(page);
  await page.goto('/services');
  await expect(page.locator('main h1')).toBeVisible();

  await page.keyboard.press('Tab');
  const skip = page.getByRole('link', { name: 'Skip to content' });
  await expect(skip).toBeFocused();
  await expect(skip).toBeInViewport();

  await page.keyboard.press('Enter');
  await expect(page.locator('main#main-content')).toBeFocused();
  await page.keyboard.press('Tab');
  const inMain = await page.evaluate(() =>
    document.querySelector('main')!.contains(document.activeElement),
  );
  expect(inMain).toBe(true);
});

test('Skip to content is translated in French', async ({ page }) => {
  await mockApis(page);
  await page.addInitScript(() => localStorage.setItem('mcbh.language', 'fr'));
  await page.goto('/services');
  await expect(page.locator('main h1')).toBeVisible();
  await page.keyboard.press('Tab');
  await expect(page.getByRole('link', { name: 'Aller au contenu' })).toBeFocused();
});

test('the Edit service overlay keeps Tab inside, closes with Esc and gives focus back', async ({
  page,
}) => {
  await mockApis(page);
  await page.goto('/admin/services?testRole=ADMIN');

  const edit = page.getByRole('button', { name: 'Edit Haircut' });
  await expect(edit).toBeVisible();
  await tabTo(page, edit);
  await page.keyboard.press('Enter');

  const dialog = page.getByRole('dialog');
  await expect(dialog).toBeVisible();
  for (let i = 0; i < 25; i++) {
    await page.keyboard.press('Tab');
    expect(await dialog.evaluate((d) => d.contains(document.activeElement))).toBe(true);
  }
  await page.keyboard.press('Shift+Tab');
  expect(await dialog.evaluate((d) => d.contains(document.activeElement))).toBe(true);

  await page.keyboard.press('Escape');
  await expect(dialog).toBeHidden();
  await expect(edit).toBeFocused();
});

test('booking with the keyboard: Continue focuses the date, Change barber focuses the barber', async ({
  page,
}) => {
  await mockApis(page);
  await page.goto(`/book?serviceId=${haircut.serviceId}&testRole=CUSTOMER`);

  const samRadio = page.getByRole('radio', { name: /Sam Fade/ });
  await tabTo(page, page.getByRole('radio', { name: /No preference/ }));
  await page.keyboard.press('ArrowDown');
  await expect(samRadio).toBeChecked();

  await tabTo(page, page.getByRole('button', { name: 'Continue' }));
  await page.keyboard.press('Enter');
  await expect(page.locator('#booking-date')).toBeFocused();

  await page.keyboard.press('Shift+Tab');
  await expect(page.getByRole('button', { name: 'Change barber' })).toBeFocused();
  await page.keyboard.press('Enter');
  await expect(samRadio).toBeFocused();
  await expect(samRadio).toBeChecked();
});
