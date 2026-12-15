import { test, expect, Page } from '@playwright/test';

const ME = '**/api/v1/barbers/me';
const DATE = '2099-11-12';

async function setup(page: Page) {
  const shop = Array.from({ length: 7 }, (_, i) => ({
    dayOfWeek: i + 1,
    openTime: i === 6 ? null : '10:00:00',
    closeTime: i === 6 ? null : i === 5 ? '18:00:00' : '19:00:00',
    closed: i === 6,
  }));
  let weeklyHours = Array.from({ length: 7 }, (_, i) => ({
    dayOfWeek: i + 1, working: false, startTime: null, endTime: null, breakStart: null, breakEnd: null,
  }));
  let timeOff: Record<string, unknown>[] = [];
  const availability = () => ({ barberId: 'b1', weeklyHours, timeOff });
  await page.route('**/api/v1/shop-hours', r => r.fulfill({ json: { weeklyHours: shop, closedDates: [] } }));
  await page.route(`${ME}/availability`, async r => {
    if (r.request().method() === 'PUT') weeklyHours = r.request().postDataJSON().days;
    await r.fulfill({ json: availability() });
  });
  await page.route(`${ME}/time-off`, async r => {
    const item = { timeOffId: 't1', ...r.request().postDataJSON() };
    timeOff.push(item);
    await r.fulfill({ status: 201, json: item });
  });
  await page.route(`${ME}/time-off/*`, async r => {
    timeOff = timeOff.filter(t => !r.request().url().endsWith(String(t['timeOffId'])));
    await r.fulfill({ status: 204 });
  });
  await page.route(`${ME}/availability/check`, r => r.fulfill({ json: { affectedAppointments: 0 } }));
  await page.route(`${ME}/time-off/check`, r => r.fulfill({ json: { affectedAppointments: 0 } }));
  await page.goto('/barber/availability?testRole=BARBER');
  await expect(page.locator('#works-1')).toBeVisible();
}

test('barber saves weekly hours with a break; changes survive refresh', async ({ page }) => {
  await setup(page);
  await page.locator('#works-1').check();
  await expect(page.locator('#start-1')).toHaveValue('10:00');
  await page.locator('#end-1').selectOption('17:00');
  await page.getByRole('button', { name: '+ Add break' }).first().click();
  const request = page.waitForRequest(r => r.url().endsWith('/api/v1/barbers/me/availability') && r.method() === 'PUT');
  await page.getByRole('button', { name: 'Save changes' }).click();
  const body = (await request).postDataJSON();
  expect(body.days).toHaveLength(7);
  expect(body.days[0]).toMatchObject({ dayOfWeek: 1, working: true, startTime: '10:00', endTime: '17:00', breakStart: '13:00', breakEnd: '13:30' });
  await expect(page.getByText('Availability saved. Clients see your new hours now.')).toBeVisible();
  await page.reload();
  await expect(page.locator('#end-1')).toHaveValue('17:00');
  await expect(page.locator('#works-2')).not.toBeChecked();
});

test('hours after the shop closes block saving', async ({ page }) => {
  await setup(page);
  await page.locator('#works-6').check();
  await page.locator('#end-6').selectOption('19:00');
  await expect(page.getByText('The shop closes at 18:00 on Saturday. Change the end time to 18:00 or earlier.')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Save changes' })).toBeDisabled();
});

test('barber adds and removes time off, with bilingual controls', async ({ page }) => {
  await setup(page);
  await page.getByRole('button', { name: '+ Add time off' }).click();
  await page.locator('#time-off-start').fill(DATE);
  await page.locator('#time-off-reason').fill('Dentist');
  await page.getByRole('dialog').getByRole('button', { name: 'Add time off' }).click();
  await expect(page.getByText('Time off added. Clients can\'t book you on those days.')).toBeVisible();
  await expect(page.locator('.time-off-item')).toContainText('Dentist');

  await page.locator('app-language-switcher button').click();
  await expect(page.getByRole('heading', { name: 'Mes disponibilités' })).toBeVisible();
  await page.locator('.time-off-item').getByRole('button').click();
  await expect(page.getByText('Congé retiré.')).toBeVisible();
  await expect(page.locator('.time-off-item')).toHaveCount(0);
});

for (const role of ['CUSTOMER', 'ADMIN']) {
  test(`${role} cannot open My Availability`, async ({ page }) => {
    await page.goto(`/barber/availability?testRole=${role}`);
    await expect(page.getByRole('heading', { name: 'This page is for barbers' })).toBeVisible();
    await expect(page.locator('#works-1')).toHaveCount(0);
  });
}
