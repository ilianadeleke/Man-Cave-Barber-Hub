import { test, expect, Page } from '@playwright/test';

test.use({ timezoneId: 'America/Toronto' });
test.skip(({ isMobile }) => !isMobile, 'Narrow layouts are checked in the mobile project');

const haircut = {
  serviceId: 'haircut',
  name: 'Haircut',
  description: 'Haircut and wash',
  category: 'HAIRCUT',
  durationMinutes: 30,
  price: 35,
  active: true,
  badge: null,
  priceFrom: false,
};
const barber = {
  barberId: 'barber-sam',
  firstName: 'Sam',
  lastName: 'Fade',
  bio: 'Specializes in fades',
  profilePhotoUrl: null,
  serviceIds: ['haircut'],
  email: 'sam@example.com',
  phoneNumber: '5145550100',
  barberPercentage: 60,
  shopPercentage: 40,
  active: true,
  role: 'BARBER',
  barberStatus: 'ACTIVE',
};
const shop = {
  businessName: 'Man Cave Barber Hub',
  email: 'shop@example.com',
  phone: '+15145550100',
  street: '123 Main Street',
  city: 'Longueuil',
  province: 'QC',
  postalCode: 'J4K 1A1',
  gstNumber: '123456789RT0001',
  qstNumber: '1234567890TQ0001',
  gstRate: 5,
  qstRate: 9.975,
  invoicePrefix: 'INV-',
  invoiceNote: 'Thank you!',
  updatedAt: '2027-01-04',
};

async function mockApis(page: Page) {
  await page.clock.setFixedTime(new Date('2027-01-04T08:00:00-05:00'));
  const weeklyHours = Array.from({ length: 7 }, (_, i) => ({
    dayOfWeek: i + 1,
    closed: false,
    openTime: '09:00:00',
    closeTime: '19:00:00',
  }));
  const responses = {
    services: [haircut],
    'services/all': [haircut],
    barbers: [barber],
    'barbers/active': [barber],
    'shop-hours': { weeklyHours, closedDates: [] },
    'barbers/me/availability': {
      barberId: barber.barberId,
      weeklyHours: weeklyHours.map((day) => ({
        dayOfWeek: day.dayOfWeek,
        working: true,
        startTime: '10:00',
        endTime: '17:00',
        breakStart: '12:00',
        breakEnd: '12:30',
      })),
      timeOff: [],
    },
    'invoices/settings': shop,
    'invoices/shop-info': shop,
    'invoices/tax-rates': { gstRate: 5, qstRate: 9.975 },
    'rewards/earning-rule': { method: 'VISIT', points: 10, updatedAt: '2027-01-04' },
    'rewards/all': [
      {
        rewardId: 'reward-1',
        name: 'Free haircut',
        description: 'A complimentary haircut',
        pointsCost: 100,
        active: true,
      },
    ],
    'customers/me': { firstName: 'Alex', lastName: 'Martin', email: 'alex@example.com' },
    'appointments/appointment-1': {
      appointmentId: 'appointment-1',
      serviceId: 'haircut',
      serviceName: 'Haircut',
      barberId: barber.barberId,
      barberName: 'Sam Fade',
      date: '2027-01-05',
      startTime: '10:00',
      endTime: '10:30',
      durationMinutes: 30,
      price: 35,
      status: 'BOOKED',
    },
  };
  for (const [path, json] of Object.entries(responses)) {
    await page.route(new RegExp('/api/v1/' + path + '(?:\\?.*)?$'), (route) =>
      route.fulfill({ json }),
    );
  }
  await page.route('**/api/v1/appointments/slots/week*', (route) =>
    route.fulfill({
      json: {
        serviceId: 'haircut',
        serviceName: 'Haircut',
        durationMinutes: 30,
        price: 35,
        stepMinutes: 30,
        days: Array.from({ length: 7 }, (_, i) => ({
          date: '2027-01-' + String(i + 4).padStart(2, '0'),
          workingHours:
            i === 1 ? [{ barberId: barber.barberId, startTime: '10:00', endTime: '11:00' }] : [],
          slots:
            i === 1
              ? [
                  {
                    barberId: barber.barberId,
                    barberName: 'Sam Fade',
                    startTime: '10:00',
                    endTime: '10:30',
                  },
                ]
              : [],
        })),
      },
    }),
  );
}

async function fits(page: Page, label: string) {
  await page.evaluate(() => document.fonts.ready);
  for (const width of [360, 390, 430]) {
    await page.setViewportSize({ width, height: 844 });
    await expect
      .poll(
        () =>
          page.evaluate(() => ({
            width: document.documentElement.clientWidth,
            overflow:
              Math.max(document.documentElement.scrollWidth, document.body.scrollWidth) -
              document.documentElement.clientWidth,
          })),
        { message: label + ' at ' + width },
      )
      .toEqual({ width, overflow: 0 });
    const small = await page
      .locator(
        'button, a[href], select, textarea, summary, input:not([type=radio], [type=checkbox], [type=hidden], .visually-hidden), label:has(input[type=radio], input[type=checkbox]), label.btn',
      )
      .evaluateAll((elements) =>
        elements
          .filter((el) => {
            const style = getComputedStyle(el);
            return (
              el.getClientRects().length &&
              style.visibility !== 'hidden' &&
              el.getBoundingClientRect().height < 43.9
            );
          })
          .map((el) => el.tagName + ' ' + el.className + ' ' + el.textContent?.trim().slice(0, 40)),
      );
    expect(small, label + ' touch targets at ' + width).toEqual([]);
  }
}

for (const lang of ['en', 'fr']) {
  test.describe(lang, () => {
    test.beforeEach(async ({ page }) => {
      await page.addInitScript((language) => localStorage.setItem('mcbh.language', language), lang);
      await mockApis(page);
    });

    test('public and account screens fit the phone widths', async ({ page }) => {
      test.setTimeout(120_000);
      for (const path of [
        '/',
        '/services',
        '/barbers',
        '/about',
        '/contact',
        '/login',
        '/signup',
        '/forgot-password',
        '/signup/complete?testRole=CUSTOMER&testProfile=missing',
        '/verify-email?testRole=CUSTOMER',
        '/server-error',
        '/offline',
        '/session-expired',
        '/access-denied',
        '/not-a-page',
      ]) {
        await page.goto(path);
        await expect(
          page.locator('main h1, main > app-about-page p, main > app-contact-page p').first(),
        ).toBeVisible();
        await fits(page, path);
      }
    });

    test('opens and closes the role-filtered menu', async ({ page }) => {
      await page.goto('/?testRole=ADMIN');
      const menu = page.locator('.menu-toggle');
      const nav = page.getByRole('navigation', {
        name: lang === 'en' ? 'Main navigation' : 'Navigation principale',
      });
      await expect(menu).toHaveAccessibleName('Menu');
      await expect(menu).toHaveAttribute('aria-expanded', 'false');
      await expect(nav).not.toBeVisible();
      const actions = page.locator('#header-account-actions');
      await expect(actions).not.toBeVisible();
      await menu.click();
      await expect(actions).toBeVisible();
      await expect(menu).toHaveText('✕');
      await expect(nav).toBeVisible();
      await expect(menu).toHaveAttribute('aria-expanded', 'true');
      await expect(nav.locator('a[href="/admin"]')).toBeVisible();
      await expect(nav.locator('a[href="/customer"]')).toHaveCount(0);
      await fits(page, 'open menu');
      await nav.locator('a[href="/services"]').focus();
      await page.keyboard.press('Escape');
      await expect(menu).toBeFocused();
      await expect(nav).not.toBeVisible();
      await expect(actions).not.toBeVisible();
      await expect(menu).toHaveText('☰');
      await menu.click();
      await page.locator('main h1').click();
      await expect(nav).not.toBeVisible();
      await menu.click();
      await menu.click();
      await expect(nav).not.toBeVisible();
      await menu.click();
      await nav.locator('a[href="/services"]').click();
      await expect(page).toHaveURL(/\/services$/);
      await expect(menu).toHaveAttribute('aria-expanded', 'false');
      await menu.click();
      await page.goBack();
      await expect(menu).toHaveAttribute('aria-expanded', 'false');
    });

    test('keeps a compact header and reveals guest and customer actions only when open', async ({
      page,
    }) => {
      const header = page.locator('app-header');
      const menu = header.locator('.menu-toggle');
      const language = header.locator('app-language-switcher button');
      const actions = header.locator('#header-account-actions');

      for (const role of ['', 'CUSTOMER', 'BARBER', 'ADMIN']) {
        await page.goto('/?testRole=' + role);
        await expect(language).toBeVisible();
        await expect(actions).not.toBeVisible();
        for (const width of [360, 390, 430]) {
          await page.setViewportSize({ width, height: 844 });
          await expect
            .poll(() =>
              header.evaluate((el) => {
                const controls = [
                  ...el.querySelectorAll('.menu-toggle, .brand, app-language-switcher button'),
                ];
                const centers = controls.map((control) => {
                  const rect = control.getBoundingClientRect();
                  return rect.top + rect.height / 2;
                });
                return Math.max(...centers) - Math.min(...centers);
              }),
            )
            .toBeLessThan(1);
        }
        await menu.click();
        await expect(language).toBeVisible();
        await expect(actions).toBeVisible();
        if (role) {
          await expect(actions.locator('button')).toHaveText(
            lang === 'en' ? 'Log out' : 'Déconnexion',
          );
          await expect(actions.locator('a[href="/customer/book"]')).toHaveCount(
            role === 'CUSTOMER' ? 1 : 0,
          );
          await expect(actions.locator('a[href="/login"]')).toHaveCount(0);
        } else {
          await expect(actions.locator('a[href="/login"]')).toBeVisible();
          await expect(actions.locator('a[href="/signup"]')).toBeVisible();
        }
        await fits(page, role + ' open menu');
      }
    });

    test('admin pages, table scrollers and dialogs fit', async ({ page }) => {
      test.setTimeout(120_000);
      await page.goto('/admin?testRole=ADMIN');
      await expect(page.locator('main h1').first()).toBeVisible();
      await fits(page, 'admin dashboard');
      for (const path of ['services', 'employees', 'rewards']) {
        await page.goto('/admin/' + path + '?testRole=ADMIN');
        const table = page.locator('.table-scroll');
        await expect(table.locator('tbody tr').first()).toBeVisible();
        await fits(page, path);
        await page.setViewportSize({ width: 360, height: 844 });
        await expect(table.locator('th').first()).toHaveCSS('overflow-wrap', 'break-word');
        expect(
          await table.evaluate((el) => {
            el.scrollLeft = el.scrollWidth;
            return el.scrollLeft;
          }),
        ).toBeGreaterThan(0);
        await page.locator('button.add, button.add-button').first().click();
        const dialog = page.getByRole('dialog');
        await expect(dialog).toBeVisible();
        await fits(page, path + ' dialog');
        if (path === 'employees') {
          await expect(dialog.locator('#email')).toHaveAttribute('type', 'email');
          await expect(dialog.locator('#phoneNumber')).toHaveAttribute('type', 'tel');
          await expect(dialog.locator('#barberPercentage')).toHaveAttribute('inputmode', 'decimal');
        }
        await page.keyboard.press('Escape');
        await expect(dialog).not.toBeVisible();
      }
      await page.goto('/admin/settings?testRole=ADMIN');
      await page.locator('#settings-business-hours > summary').click();
      await expect(page.locator('#open-1')).toBeVisible();
      await page.locator('#settings-billing > summary').click();
      await page.locator('#settings-billing-invoices > summary').click();
      await expect(page.locator('#billing-email')).toBeVisible();
      await fits(page, 'settings with both panels expanded');
    });

    test('customer and barber layouts fit', async ({ page }) => {
      test.setTimeout(120_000);
      for (const path of [
        '/customer?testRole=CUSTOMER',
        '/customer/book?testRole=CUSTOMER',
        '/customer/book/confirmed/appointment-1?testRole=CUSTOMER',
        '/barber?testRole=BARBER',
        '/barber/availability?testRole=BARBER',
      ]) {
        await page.goto(path);
        await expect(page.locator('main h1').first()).toBeVisible();
        if (path.includes('availability')) await expect(page.locator('#works-1')).toBeVisible();
        if (path.includes('/book?'))
          await expect(page.locator('input[name="service"]').first()).toBeAttached();
        if (path.includes('/confirmed/'))
          await expect(page.getByRole('heading', { name: /Sam Fade/ })).toBeVisible();
        await fits(page, path);
        if (path.includes('/book?')) {
          await page.getByRole('radio', { name: /^Haircut/ }).check();
          await page.getByRole('radio', { name: /Sam Fade/ }).check();
          await expect(page.locator('label.time').first()).toBeVisible();
          await fits(page, 'booking date and time controls');
        }
      }
      await page.locator('.add-time-off').click();
      await expect(page.getByRole('dialog')).toBeVisible();
      await fits(page, 'time off dialog');
    });
  });
}
