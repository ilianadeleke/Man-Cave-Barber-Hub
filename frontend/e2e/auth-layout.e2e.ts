import { expect, test } from '@playwright/test';

for (const language of ['en', 'fr'] as const) {
  test(`signed-in profile completion fits the viewport (${language})`, async ({
    page,
    isMobile,
  }) => {
    await page.addInitScript((lang) => localStorage.setItem('mcbh.language', lang), language);
    await page.goto('/signup/complete?testRole=CUSTOMER&testProfile=missing');
    await expect(page.getByRole('heading', { level: 1 })).toHaveText(
      language === 'en' ? 'Complete your profile' : 'Complétez votre profil',
    );
    await expect(page.locator('html')).toHaveAttribute('lang', language);
    await expect(page.locator('#profile-email')).toHaveValue(
      'long.customer.email.for.responsive.testing@example.com',
    );
    if (isMobile) await page.locator('header .menu-toggle').click();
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

test('the header keeps the same height with a long customer name', async ({ page, isMobile }) => {
  const widths = isMobile ? [320, 390] : [820, 1024, 1280, 1440, 1536, 1920];
  const measure = async (url: string, name: string) => {
    await page.goto(url);
    await expect(page.locator('header .greeting')).toContainText(name);
    await page.evaluate(async () => {
      await document.fonts.ready;
    });
    const heights: number[] = [];
    for (const width of widths) {
      await page.setViewportSize({ width, height: 850 });
      heights.push(
        await page.locator('header').evaluate(async (el) => {
          const nextFrame = () => new Promise(requestAnimationFrame);
          for (let frame = 0; frame < 5; frame++) await nextFrame();
          return el.getBoundingClientRect().height;
        }),
      );
    }
    return heights;
  };

  const short = await measure('/customer?testRole=CUSTOMER', 'Alex');
  const long = await measure(
    '/signup/complete?testRole=CUSTOMER&testProfile=missing',
    'long.customer.email',
  );

  expect(long).toEqual(short);
});

for (const language of ['en', 'fr'] as const) {
  for (const role of ['', 'CUSTOMER', 'ADMIN']) {
    test(`the navigation stays centred (${language}, ${role || 'guest'})`, async ({
      page,
      isMobile,
    }) => {
      test.skip(isMobile, 'Phones use a left-aligned row.');
      await page.addInitScript((lang) => localStorage.setItem('mcbh.language', lang), language);
      await page.goto(`/?testRole=${role}`);
      await expect(page.locator('header .actions .btn').first()).toBeVisible();

      for (const width of [820, 1024, 1180, 1280, 1366, 1440, 1480, 1536, 1920, 1280]) {
        await page.setViewportSize({ width, height: 850 });
        await expect
          .poll(
            () =>
              page.evaluate(() => {
                const box = (selector: string) =>
                  document.querySelector(selector)!.getBoundingClientRect();
                const nav = box('header .nav');
                const header = box('header');
                const crowded = ['.brand', '.actions'].some((selector) => {
                  const other = box(`header ${selector}`);
                  return (
                    nav.left < other.right + 39 &&
                    other.left < nav.right + 39 &&
                    nav.top < other.bottom &&
                    other.top < nav.bottom
                  );
                });
                const offset = (nav.left + nav.right) / 2 - (header.left + header.right) / 2;
                return crowded ? Infinity : Math.abs(offset);
              }),
            { message: `Navigation must be centred with clear space at ${width}px` },
          )
          .toBeLessThanOrEqual(1);
      }
    });
  }
}
