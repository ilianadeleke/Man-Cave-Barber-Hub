import { test, expect } from '@playwright/test';

const cases = [
  { role: 'ADMIN', own: '/admin', denied: '/customer', title: 'Admin dashboard' },
  { role: 'CUSTOMER', own: '/customer', denied: '/admin', title: 'Customer dashboard' },
  { role: 'BARBER', own: '/barber', denied: '/admin', title: 'Barber dashboard' },
] as const;

for (const c of cases) {
  test(`${c.role} can open own dashboard and sees only its role links`, async ({ page }) => {
    await page.goto(`${c.own}?testRole=${c.role}`);
    await expect(page.getByRole('heading', { name: c.title, exact: true })).toBeVisible();
    await expect(page.locator(`app-header a[href="${c.own}"]`)).toBeVisible();
    for (const other of cases.filter(x => x.role !== c.role)) {
      await expect(page.locator(`app-header a[href="${other.own}"]`)).toHaveCount(0);
    }
    await expect(page.locator('app-header a[href="/book"]')).toHaveCount(c.role === 'CUSTOMER' ? 1 : 0);
  });
  test(`${c.role} is redirected from a forbidden dashboard`, async ({ page }) => {
    await page.goto(`${c.denied}?testRole=${c.role}`);
    await expect(page).toHaveURL(new RegExp(`${c.own}\\?accessDenied=1$`));
    await expect(page.getByRole('heading', { name: c.title, exact: true })).toBeVisible();
    await expect(page.getByText('You do not have permission to access that page.', { exact: true })).toBeVisible();
    await page.locator('app-language-switcher button').click();
    await expect(page.getByText('Vous n’avez pas l’autorisation d’accéder à cette page.', { exact: true })).toBeVisible();
  });
}

test('Guest can open public home and cannot see privileged links', async ({ page }) => {
  await page.goto('/');
  await expect(page.locator('app-header a[href="/login"]')).toBeVisible();
  for (const path of ['/admin', '/customer', '/barber', '/book']) {
    await expect(page.locator(`app-header a[href="${path}"]`)).toHaveCount(0);
  }
});
