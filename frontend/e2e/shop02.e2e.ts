import { test, expect } from '@playwright/test';

const serviceId = '11111111-1111-4111-8111-111111111111';

test('admin can add an employee using a catalog service', async ({ page }) => {
  let employees: Record<string, unknown>[] = [];
  await page.route('**/api/v1/services', route => route.fulfill({ json: [{ serviceId, name: 'Haircut', active: true }] }));
  await page.route('**/api/v1/barbers', async route => {
    if (route.request().method() === 'POST') {
      const payload = route.request().postDataJSON();
      expect(payload.serviceIds).toEqual([serviceId]);
      expect(payload.role).toBe('BARBER');
      expect(payload.shopPercentage).toBe(40);
      const created = { ...payload, barberId: 'test-barber', invitationRequested: true };
      employees = [created];
      await route.fulfill({ status: 201, json: created });
    } else {
      await route.fulfill({ json: employees });
    }
  });
  await page.goto('/admin/employees?testRole=ADMIN');
  await expect(page.getByRole('heading', { name: 'Employee Management' })).toBeVisible();
  await page.getByRole('button', { name: /Add barber/ }).click();
  await expect(page.getByRole('dialog')).toBeVisible();
  await page.keyboard.press('Escape');
  await expect(page.getByRole('dialog')).not.toBeVisible();
  await expect(page.getByRole('button', { name: /Add barber/ })).toBeFocused();
  await page.getByRole('button', { name: /Add barber/ }).click();
  await page.locator('#firstName').fill('Test');
  await page.locator('#lastName').fill('Barber');
  await page.locator('#email').fill('employee@example.com');
  await page.locator('#phoneNumber').fill('5145550100');
  await page.getByLabel('Haircut').check();
  await page.getByRole('button', { name: 'Add barber', exact: true }).click();
  await expect(page.getByText('Barber account created. Invitation requested.')).toBeVisible();
  await expect(page.getByText('employee@example.com')).toBeVisible();
});

for (const role of ['CUSTOMER', 'BARBER']) {
  test(`${role} cannot open employee management`, async ({ page }) => {
    await page.goto(`/admin/employees?testRole=${role}`);
    await expect(page.getByRole('heading', { name: 'This page is for the admin', exact: true })).toBeVisible();
    await expect(page.getByRole('heading', { name: 'Employee Management' })).toHaveCount(0);
  });
}

test('customer can select an active barber without private employee data', async ({ page }) => {
  await page.route('**/api/v1/barbers/active*', route => route.fulfill({ json: [
      { barberId: 'test-barber', firstName: 'Test', lastName: 'Barber', bio: null, profilePhotoUrl: null, serviceIds: [serviceId] },
    ] }));
  await page.goto(`/book?serviceId=${serviceId}&testRole=CUSTOMER`);
  await page.getByRole('radio', { name: /Test Barber/ }).check();
  await page.getByRole('button', { name: 'Continue' }).click();
  await expect(page).toHaveURL(/barberId=test-barber/);
});

