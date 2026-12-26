import { test, expect, Page } from '@playwright/test';

const id = 'test-barber';
const serviceId = '11111111-1111-4111-8111-111111111111';
const base = '**/api/v1/barbers';
const png = {
  name: 'photo.png',
  mimeType: 'image/png',
  buffer: Buffer.from(
    'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jc1sAAAAASUVORK5CYII=',
    'base64',
  ),
};

async function setup(page: Page) {
  let employee = {
    barberId: id,
    firstName: 'Marco',
    lastName: 'Test',
    email: 'marco@example.com',
    phoneNumber: '+15145550100',
    barberPercentage: 60,
    shopPercentage: 40,
    barberStatus: 'ACTIVE',
    bio: 'Fades',
    profilePhotoUrl: null as string | null,
    serviceIds: [serviceId],
  };
  let uploads = 0;
  await page.route('**/api/v1/services', (route) =>
    route.fulfill({ json: [{ serviceId, name: 'Haircut', active: true }] }),
  );
  await page.route(base, (route) => route.fulfill({ json: [employee] }));
  await page.route(`${base}/${id}`, async (route) => {
    // Mirror the real profile endpoint: a normal update cannot change an image.
    employee = { ...employee, ...route.request().postDataJSON(), profilePhotoUrl: employee.profilePhotoUrl };
    await route.fulfill({ json: employee });
  });
  await page.route(`${base}/${id}/photo`, async (route) => {
    if (route.request().method() === 'PUT') {
      expect(route.request().headers()['content-type']).toContain('multipart/form-data');
      employee.profilePhotoUrl = `/images/barber-placeholder.png?version=${++uploads}`;
    } else {
      expect(route.request().method()).toBe('DELETE');
      employee.profilePhotoUrl = null;
    }
    await route.fulfill({ json: employee });
  });
  await page.route('**/api/v1/barbers/active*', (route) =>
    route.fulfill({
      json: [{
        barberId: employee.barberId,
        firstName: employee.firstName,
        lastName: employee.lastName,
        bio: employee.bio,
        profilePhotoUrl: employee.profilePhotoUrl,
        serviceIds: employee.serviceIds,
      }],
    }),
  );
  await page.goto('/admin/employees?testRole=ADMIN');
  await expect(page.getByText(employee.email)).toBeVisible();
}

test('admin uploads, replaces and removes a picture; public cards reflect the result', async ({ page }) => {
  await setup(page);
  const edit = () => page.getByRole('button', { name: 'Edit Marco Test' }).click();
  const dialog = page.getByRole('dialog', { name: 'Edit barber' });
  const listPhoto = page.getByRole('table').getByRole('img', { name: 'Photo of Marco Test' });
  await edit();
  await dialog.locator('input[type=file]').setInputFiles(png);
  await expect(dialog.getByRole('img', { name: 'Photo of Marco Test' })).toBeVisible();
  await dialog.getByRole('button', { name: 'Save changes' }).click();
  await expect(dialog).toBeHidden();
  await expect(listPhoto).toHaveAttribute('src', /version=1/);

  await edit();
  await dialog.locator('input[type=file]').setInputFiles(png);
  await dialog.getByRole('button', { name: 'Save changes' }).click();
  await expect(dialog).toBeHidden();
  await expect(listPhoto).toHaveAttribute('src', /version=2/);
  await page.reload();
  await expect(listPhoto).toHaveAttribute('src', /version=2/);

  await page.goto('/barbers');
  await expect(page.getByRole('img', { name: 'Photo of Marco Test' })).toBeVisible();
  await page.goto(`/customer/book?serviceId=${serviceId}&testRole=CUSTOMER`);
  await expect(
    page.locator('.choice.barber').filter({ hasText: 'Marco Test' }).locator('img.avatar'),
  ).toHaveAttribute('src', /version=2/);

  await page.goto('/admin/employees?testRole=ADMIN');
  await edit();
  await dialog.getByRole('button', { name: 'Remove photo', exact: true }).click();
  await dialog.getByRole('button', { name: 'Save changes' }).click();
  await expect(dialog).toBeHidden();
  await expect(page.locator('app-barber-avatar .placeholder')).toHaveText('MT');
  await page.goto('/barbers');
  await expect(page.locator('app-barber-avatar .placeholder')).toHaveText('MT');
});

test('invalid and oversized files show a localized error and cannot be saved', async ({ page }) => {
  await setup(page);
  await page.getByRole('button', { name: 'Edit Marco Test' }).click();
  const dialog = page.getByRole('dialog', { name: 'Edit barber' });
  await dialog.locator('input[type=file]').setInputFiles({
    name: 'invalid.txt',
    mimeType: 'text/plain',
    buffer: Buffer.from('not an image'),
  });
  await expect(dialog.getByRole('alert')).toContainText('Choose a JPEG, PNG or WebP image.');
  await expect(dialog.getByRole('button', { name: 'Save changes' })).toBeDisabled();
  await dialog.locator('input[type=file]').setInputFiles({
    name: 'large.png',
    mimeType: 'image/png',
    buffer: Buffer.alloc(2 * 1024 * 1024 + 1),
  });
  await expect(dialog.getByRole('alert')).toContainText('no larger than 2 MB');
  await dialog.getByRole('button', { name: 'Undo photo change' }).click();
  await expect(dialog.getByRole('alert')).toHaveCount(0);
  await dialog.getByRole('button', { name: 'Cancel' }).click();
  await page.locator('app-language-switcher button').click();
  await page.getByRole('button', { name: 'Modifier Marco Test' }).click();
  await expect(page.getByRole('dialog').getByText('JPEG, PNG ou WebP, maximum 2 Mo.')).toBeVisible();
});
