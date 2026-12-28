import { test, expect } from '@playwright/test';

const cases = [
  {
    role: 'ADMIN',
    own: '/admin',
    denied: '/customer',
    title: 'Dashboard',
    deniedTitle: 'This page is for customers',
    deniedTitleFr: 'Cette page est réservée aux clients',
    toDashboard: 'Go to the admin dashboard',
  },
  {
    role: 'CUSTOMER',
    own: '/customer',
    denied: '/admin',
    title: 'Dashboard',
    deniedTitle: 'This page is for the admin',
    deniedTitleFr: "Cette page est réservée à l'administrateur",
    toDashboard: 'Go to my dashboard',
  },
  {
    role: 'BARBER',
    own: '/barber',
    denied: '/admin',
    title: 'Dashboard',
    deniedTitle: 'This page is for the admin',
    deniedTitleFr: "Cette page est réservée à l'administrateur",
    toDashboard: 'Go to my schedule',
  },
] as const;

for (const c of cases) {
  test(`${c.role} can open own dashboard and sees only its role links`, async ({
    page,
    isMobile,
  }) => {
    await page.goto(`${c.own}?testRole=${c.role}`);
    await expect(page.getByRole('heading', { name: c.title, exact: true })).toBeVisible();
    if (isMobile) await page.locator('app-header .menu-toggle').click();
    await expect(page.locator(`app-header a[href="${c.own}"]`)).toBeVisible();
    for (const other of cases.filter((x) => x.role !== c.role)) {
      await expect(page.locator(`app-header a[href="${other.own}"]`)).toHaveCount(0);
    }
    await expect(page.locator('app-header a[href="/customer/book"]')).toHaveCount(
      c.role === 'CUSTOMER' ? 1 : 0,
    );
  });
  test(`${c.role} sees Access denied on a forbidden dashboard`, async ({ page }) => {
    await page.goto(`${c.denied}?testRole=${c.role}`);
    // Since MCBH-61 the guard shows the Access denied page in place (skipLocationChange): the URL does not change.
    await expect(page).toHaveURL(new RegExp(`${c.denied}\\?testRole=${c.role}$`));
    await expect(page.getByRole('heading', { name: c.deniedTitle, exact: true })).toBeVisible();
    await expect(page.getByText('403')).toBeVisible();
    await page.locator('app-language-switcher button').click();
    await expect(page.getByRole('heading', { name: c.deniedTitleFr, exact: true })).toBeVisible();
    await page.locator('app-language-switcher button').click();
    await page.getByRole('link', { name: c.toDashboard }).click();
    await expect(page.getByRole('heading', { name: c.title, exact: true })).toBeVisible();
  });
}

test('Guest can open public home and cannot see privileged links', async ({ page, isMobile }) => {
  await page.goto('/');
  if (isMobile) await page.locator('app-header .menu-toggle').click();
  await expect(page.locator('app-header a[href="/login"]')).toBeVisible();
  for (const path of ['/admin', '/customer', '/barber', '/customer/book']) {
    await expect(page.locator(`app-header a[href="${path}"]`)).toHaveCount(0);
  }
});
