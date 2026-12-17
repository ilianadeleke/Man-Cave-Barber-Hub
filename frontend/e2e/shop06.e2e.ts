import { test, expect, Page } from '@playwright/test';

const barberId = 'test-barber';
const haircutId = '11111111-1111-4111-8111-111111111111';
const beardId = '22222222-2222-4222-8222-222222222222';
const base = '**/api/v1/barbers';

async function setup(page: Page, upcomingAppointments = 0) {
  let employee = {
    barberId,
    firstName: 'Marco',
    lastName: 'Test',
    email: 'marco@example.com',
    phoneNumber: '+15145550100',
    barberPercentage: 60,
    shopPercentage: 40,
    barberStatus: 'ACTIVE',
    bio: 'Fades',
    profilePhotoUrl: null,
    serviceIds: [haircutId],
  };
  await page.route('**/api/v1/services', (route) =>
    route.fulfill({
      json: [
        { serviceId: haircutId, name: 'Haircut', active: true },
        { serviceId: beardId, name: 'Beard', active: true },
      ],
    }),
  );
  await page.route(base, (route) => route.fulfill({ json: [employee] }));
  await page.route(`${base}/${barberId}/deactivation-preview`, (route) =>
    route.fulfill({ json: { upcomingAppointments } }),
  );
  await page.route(/\/api\/v1\/barbers\/test-barber(?:\?.*)?$/, async (route) => {
    const request = route.request();
    if (request.method() === 'PUT') {
      employee = { ...employee, ...request.postDataJSON() };
    } else if (request.method() === 'DELETE') {
      expect(new URL(request.url()).searchParams.get('confirmUpcoming')).toBe(
        String(upcomingAppointments > 0),
      );
      employee = { ...employee, barberStatus: 'INACTIVE' };
    }
    await route.fulfill({ json: employee });
  });
  await page.goto('/admin/employees?testRole=ADMIN');
  await expect(page.getByText('marco@example.com')).toBeVisible();
}

test('admin edits profile, commission and services; updates survive refresh', async ({ page }) => {
  await setup(page);
  await page.getByRole('button', { name: 'Edit Marco Test' }).click();
  const dialog = page.getByRole('dialog', { name: 'Edit barber' });
  await expect(dialog).toBeVisible();
  await expect(dialog.locator('#firstName')).toHaveValue('Marco');
  await expect(dialog.getByLabel('Haircut')).toBeChecked();
  await dialog.locator('#firstName').fill('Marc');
  await dialog.locator('#barberPercentage').fill('65');
  await expect(dialog.locator('#shopPercentage')).toHaveValue('35');
  await dialog.getByLabel('Haircut').uncheck();
  await dialog.getByLabel('Beard').check();
  const request = page.waitForRequest((r) => r.method() === 'PUT' && r.url().endsWith(barberId));
  await dialog.getByRole('button', { name: 'Save changes' }).click();
  expect((await request).postDataJSON()).toMatchObject({
    firstName: 'Marc',
    barberPercentage: 65,
    shopPercentage: 35,
    serviceIds: [beardId],
    barberStatus: 'ACTIVE',
  });
  await expect(dialog).toHaveCount(0);
  await expect(page.getByText('Barber information updated.')).toBeVisible();
  await page.reload();
  await expect(page.getByRole('button', { name: 'Edit Marc Test' })).toBeVisible();
  await expect(page.getByText('65 / 35%')).toBeVisible();
});

test('admin cancels editing without saving', async ({ page }) => {
  await setup(page);
  await page.getByRole('button', { name: 'Edit Marco Test' }).click();
  const dialog = page.getByRole('dialog', { name: 'Edit barber' });
  await dialog.locator('#firstName').fill('Changed');
  await dialog.getByRole('button', { name: 'Cancel' }).click();
  await expect(dialog).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Edit Marco Test' })).toBeVisible();
});

test('admin deactivates a barber without removing the staff record', async ({ page }) => {
  await setup(page);
  await page.getByRole('button', { name: 'Remove Marco Test' }).click();
  const dialog = page.getByRole('dialog', { name: 'Remove Marco Test?' });
  await expect(dialog).toBeVisible();
  await dialog.getByRole('button', { name: 'Remove barber' }).click();
  await expect(page.getByText('Barber deactivated.')).toBeVisible();
  await expect(page.getByText('Inactive', { exact: true })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Remove Marco Test' })).toHaveCount(0);
  await expect(page.getByRole('button', { name: 'Edit Marco Test' })).toBeVisible();
  await expect(page.locator('.summary-value')).toHaveText(['1', '0', '1']);
  await page.reload();
  await expect(page.getByText('Inactive', { exact: true })).toBeVisible();
  await expect(page.getByText('marco@example.com')).toBeVisible();
});

test('upcoming appointment warning can be cancelled or confirmed in French', async ({ page }) => {
  await setup(page, 2);
  await page.locator('app-language-switcher button').click();
  await page.getByRole('button', { name: 'Retirer Marco Test' }).click();
  const dialog = page.getByRole('dialog', { name: 'Retirer Marco Test ?' });
  await expect(dialog.getByRole('alert')).toContainText('Rendez-vous à venir : 2');
  await dialog.getByRole('button', { name: 'Annuler' }).click();
  await expect(page.getByRole('button', { name: 'Retirer Marco Test' })).toBeVisible();
  await page.getByRole('button', { name: 'Retirer Marco Test' }).click();
  await expect(dialog.getByRole('alert')).toContainText('Rendez-vous à venir : 2');
  await dialog.getByRole('button', { name: 'Retirer le barbier' }).click();
  await expect(page.getByText('Barbier désactivé.')).toBeVisible();
});

for (const role of ['CUSTOMER', 'BARBER']) {
  test(`${role} cannot access employee editing or deactivation`, async ({ page }) => {
    await page.goto(`/admin/employees?testRole=${role}`);
    await expect(
      page.getByRole('heading', { name: 'This page is for the admin', exact: true }),
    ).toBeVisible();
    await expect(page.locator('app-employee-management')).toHaveCount(0);
  });
}
