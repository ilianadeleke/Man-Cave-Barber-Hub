import { expect, test } from '@playwright/test';

for (const language of ['en', 'fr'] as const) {
  test(`signed-in profile completion fits the viewport (${language})`, async ({ page, isMobile }) => {
    await page.addInitScript((lang) => localStorage.setItem('mcbh.language', lang), language);
    await page.goto('/signup/complete?testRole=CUSTOMER&testProfile=missing');
    await expect(page.getByRole('heading', { level: 1 })).toHaveText(
      language === 'en' ? 'Complete your profile' : 'Complétez votre profil',
    );
    await expect(page.locator('html')).toHaveAttribute('lang', language);
    await expect(page.locator('#profile-email')).toHaveValue(
      'long.customer.email.for.responsive.testing@example.com',
    );
    await expect(page.locator('header .greeting')).toContainText('long.customer.email');
    await expect(page.locator('header .actions a[href="/customer/book"]')).toBeVisible();
    await expect(page.locator('header .actions button').last()).toBeVisible();
    await page.evaluate(async () => {
      await document.fonts.ready;
    });

    const widths = isMobile ? [320, 375, 390] : [820, 1024, 1280, 1440, 1920];
    for (const width of widths) {
      await page.setViewportSize({ width, height: 850 });
      await expect
        .poll(
          () =>
            page.evaluate(() => {
              const viewport = document.documentElement.clientWidth;
              const header = document.querySelector('header')!;
              const bounds = header.getBoundingClientRect();
              const controls = [...header.querySelectorAll('a, button, .greeting')];
              return Math.max(
                document.documentElement.scrollWidth - viewport,
                document.body.scrollWidth - viewport,
                ...controls.map((element) => {
                  const rect = element.getBoundingClientRect();
                  return Math.max(rect.right - bounds.right, bounds.left - rect.left);
                }),
              );
            }),
          { message: `Profile and header must fit ${width}px (${language})` },
        )
        .toBeLessThanOrEqual(1);
    }
  });
}
