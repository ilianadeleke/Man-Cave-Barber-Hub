import { test, expect, Page } from '@playwright/test';

const URL = '**/api/v1/shop-hours';
const DATE = '2099-12-25';
async function setup(page: Page) {
  let weeklyHours = Array.from({length: 7}, (_, i) => ({
    dayOfWeek: i + 1, openTime: i === 6 ? null : '09:00:00', closeTime: i === 6 ? null : '19:00:00', closed: i === 6,
  }));
  let closedDates: {closedDate: string; reason: string | null}[] = [];
  await page.route('**/api/v1/invoices/settings', r => r.fulfill({status: 204}));
  await page.route(URL, async r => {
    if (r.request().method() === 'PUT') {
      weeklyHours = r.request().postDataJSON().weeklyHours;
      expect(weeklyHours).toHaveLength(7);
    }
    await r.fulfill({json: {weeklyHours, closedDates}});
  });
  await page.route(`${URL}/closed-dates`, async r => {
    const item = r.request().postDataJSON(); closedDates.push(item);
    await r.fulfill({status: 201, json: item});
  });
  await page.route(`${URL}/closed-dates/*`, async r => {
    closedDates = closedDates.filter(d => !r.request().url().endsWith(d.closedDate));
    await r.fulfill({status: 204});
  });
  await page.goto('/admin/settings?testRole=ADMIN');
  await page.locator('#settings-business-hours > summary').click();
  await expect(page.locator('#open-1')).toBeVisible();
}

test('admin saves weekly hours and closes a day; changes survive refresh', async ({page}) => {
  await setup(page);
  await page.locator('#open-1').fill('10:00');
  await page.locator('#closed-2').check();
  await expect(page.locator('#open-2')).toBeDisabled();
  const request = page.waitForRequest(r => r.url().endsWith('/api/v1/shop-hours') && r.method() === 'PUT');
  await page.getByRole('button', {name: 'Save business hours'}).click();
  const body = (await request).postDataJSON();
  expect(body.weeklyHours[1]).toEqual({dayOfWeek: 2, openTime: null, closeTime: null, closed: true});
  expect(body.weeklyHours[0].openTime).toMatch(/^10:00/);
  await expect(page.getByText('Business hours saved.')).toBeVisible();
  await page.reload();
  await page.locator('#settings-business-hours > summary').click();
  await expect(page.locator('#open-1')).toHaveValue(/^10:00/);
  await expect(page.locator('#closed-2')).toBeChecked();
});

test('invalid time range prevents saving', async ({page}) => {
  await setup(page);
  await page.locator('#close-1').fill('08:00');
  await expect(page.getByText('Closing time must be after opening time.')).toBeVisible();
  await expect(page.getByRole('button', {name: 'Save business hours'})).toBeDisabled();
});

test('admin adds and removes a holiday, with bilingual controls', async ({page}) => {
  await setup(page);
  await page.locator('#holiday-date').fill(DATE);
  await page.locator('#holiday-reason').fill('Holiday');
  await page.getByRole('button', {name: 'Add holiday'}).click();
  await expect(page.getByText('Holiday added.')).toBeVisible();
  await expect(page.getByText('December 25, 2099 — Holiday')).toBeVisible();

  await page.locator('app-language-switcher button').click();
  await expect(page.getByRole('button', {name: 'Enregistrer les heures d’ouverture'})).toBeVisible();
  await expect(page.getByText('25 décembre 2099 — Holiday')).toBeVisible();

  await page.getByRole('button', {name: 'Supprimer 25 décembre 2099'}).click();
  await expect(page.getByText('Fermeture supprimée.')).toBeVisible();
  await expect(page.getByText('25 décembre 2099 — Holiday')).toHaveCount(0);
});

for (const role of ['CUSTOMER', 'BARBER']) {
  test(`${role} cannot open business hours settings`, async ({page}) => {
    await page.goto(`/admin/settings?testRole=${role}`);
    await expect(page.getByRole('heading', { name: 'This page is for the admin', exact: true })).toBeVisible();
    await expect(page.locator('#settings-business-hours')).toHaveCount(0);
  });
}
