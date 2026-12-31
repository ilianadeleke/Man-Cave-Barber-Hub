import { test, expect, Page } from '@playwright/test';

// CUST-06: the customer's My account page (view and cancel visits) and the admin's cancellation deadline.
// The clock is fixed on Monday 2027-01-04 at 08:00 in the shop's time zone.
test.use({ timezoneId: 'America/Toronto' });

interface Visit {
  appointmentId: string;
  serviceName: string;
  barberId: string;
  barberName: string;
  date: string;
  startTime: string;
  endTime: string;
  durationMinutes: number;
  price: number;
  status: 'BOOKED' | 'CANCELLED';
}

const visit = (
  appointmentId: string,
  serviceName: string,
  date: string,
  startTime: string,
): Visit => ({
  appointmentId,
  serviceName,
  barberId: 'barber-marco',
  barberName: 'Marco Rossi',
  date,
  startTime,
  endTime: '15:00',
  durationMinutes: 45,
  price: 35,
  status: 'BOOKED',
});

const NOW = new Date('2027-01-04T08:00:00-05:00');

/** A tiny fake appointments-service: it applies the deadline like the real one. */
async function mockApis(page: Page) {
  const state = {
    noticeHours: 24,
    visits: [
      visit('thursday', 'Haircut', '2027-01-07', '14:00'),
      visit('last-month', 'Haircut', '2026-12-01', '10:00'),
    ],
    cancelled: [] as string[],
  };
  const startOf = (v: Visit) => new Date(`${v.date}T${v.startTime}:00-05:00`);
  const deadlineOf = (v: Visit) => new Date(startOf(v).getTime() - state.noticeHours * 3600_000);
  const local = (d: Date) => new Date(d.getTime() - 5 * 3600_000).toISOString().slice(0, 16); // shop time, yyyy-MM-ddTHH:mm
  const view = (v: Visit) => ({
    ...v,
    cancellable: v.status === 'BOOKED' && NOW < deadlineOf(v),
    cancelDeadline: local(deadlineOf(v)),
  });

  await page.clock.setFixedTime(NOW);
  await page.route('**/api/v1/customers/me', (route) =>
    route.fulfill({ json: { firstName: 'Alex', lastName: 'Martin', email: 'alex@example.com' } }),
  );
  await page.route('**/api/v1/barbers/active*', (route) => route.fulfill({ json: [] }));
  await page.route('**/api/v1/invoices/settings', (route) => route.fulfill({ status: 204 }));
  await page.route('**/api/v1/shop-hours', (route) =>
    route.fulfill({ json: { weeklyHours: [], closedDates: [] } }),
  );
  await page.route('**/api/v1/appointments/mine', (route) => {
    const upcoming = state.visits
      .filter((v) => v.status === 'BOOKED' && startOf(v) > NOW)
      .sort((a, b) => +startOf(a) - +startOf(b));
    const history = state.visits
      .filter((v) => !upcoming.includes(v))
      .sort((a, b) => +startOf(b) - +startOf(a));
    return route.fulfill({
      json: {
        cancellationNoticeHours: state.noticeHours,
        upcoming: upcoming.map(view),
        history: history.map(view),
      },
    });
  });
  await page.route('**/api/v1/appointments/*/cancel', (route) => {
    const id = new URL(route.request().url()).pathname.split('/').at(-2);
    const found = state.visits.find((v) => v.appointmentId === id);
    if (!found) return route.fulfill({ status: 404, json: {} });
    if (!view(found).cancellable) return route.fulfill({ status: 422, json: {} });
    found.status = 'CANCELLED';
    state.cancelled.push(found.appointmentId);
    return route.fulfill({ json: view(found) });
  });
  await page.route('**/api/v1/shop-hours/cancellation-policy', (route) => {
    if (route.request().method() === 'PUT') {
      const hours = (route.request().postDataJSON() as { noticeHours: number }).noticeHours;
      if (hours < 0 || hours > 168) {
        return route.fulfill({
          status: 422,
          json: { fieldErrors: { noticeHours: 'error.policies.noticeRange' } },
        });
      }
      state.noticeHours = hours;
    }
    return route.fulfill({
      json: { noticeHours: state.noticeHours, updatedAt: '2027-01-04T13:00:00Z' },
    });
  });
  return state;
}

const nextVisit = (page: Page) => page.getByRole('article');

test('a customer sees their visits and cancels the next one', async ({ page }) => {
  test.slow(); // can run first, against a cold ng serve
  const state = await mockApis(page);

  await page.goto('/customer?testRole=CUSTOMER');
  await expect(page.getByRole('heading', { name: 'My account', level: 1 })).toBeVisible();
  await expect(page.getByText('Welcome back, Alex. Here are your visits.')).toBeVisible();

  // Next visit: Thursday, can be cancelled until Wednesday 2 p.m.
  await expect(nextVisit(page)).toContainText(/Thursday, January 7, 2027 · 2:00\sp\.m\./);
  await expect(nextVisit(page)).toContainText(
    'Haircut with Marco Rossi · 45 min · $35.00 before tax',
  );
  await expect(nextVisit(page)).toContainText(/until 2:00\sp\.m\. on Jan 6, 2027/);
  await expect(
    page.getByText('You can cancel online up to 24 hours before your visit.', { exact: false }),
  ).toBeVisible();

  // Keep my visit is focused, Escape closes without cancelling.
  await nextVisit(page)
    .getByRole('button', { name: /Cancel your Haircut/ })
    .click();
  const dialog = page.getByRole('alertdialog', { name: 'Cancel this visit?' });
  await expect(dialog.getByRole('button', { name: 'Keep my visit' })).toBeFocused();
  await page.keyboard.press('Escape');
  await expect(dialog).toBeHidden();
  expect(state.cancelled).toEqual([]);

  // Confirm.
  await nextVisit(page)
    .getByRole('button', { name: /Cancel your Haircut/ })
    .click();
  await dialog.getByRole('button', { name: 'Cancel visit' }).click();
  await expect(dialog).toBeHidden();
  expect(state.cancelled).toEqual(['thursday']);
  await expect(page.getByRole('status').filter({ hasText: 'is cancelled' })).toBeVisible();

  // Now nothing is coming up, and the visit is in the history as Cancelled.
  await expect(page.getByRole('heading', { name: 'No upcoming visit' })).toBeVisible();
  const history = page.getByRole('table');
  await expect(history.getByRole('row')).toHaveCount(3); // header + 2 visits
  await expect(history.getByRole('row', { name: /Jan 7, 2027/ })).toContainText('Cancelled');
});

test('a visit inside the deadline can only be cancelled by calling the shop', async ({ page }) => {
  const state = await mockApis(page);
  // In 9 hours: inside the 24-hour deadline.
  state.visits = [visit('today', 'Beard trim', '2027-01-04', '17:00')];

  await page.goto('/customer?testRole=CUSTOMER');

  await expect(nextVisit(page)).toContainText('Beard trim');
  await expect(nextVisit(page)).toContainText(
    "It's too late to cancel online. Please call the shop.",
  );
  await expect(nextVisit(page).getByRole('button', { name: /Cancel/ })).toHaveCount(0);
});

test('the admin changes the deadline and customers follow it', async ({ page }) => {
  const state = await mockApis(page);

  await page.goto('/admin/settings?testRole=ADMIN');
  await page.locator('#settings-cancellations > summary').click();
  const hours = page.getByLabel('Cancellation deadline (hours before the visit)');
  await expect(hours).toHaveValue('24');

  // Out of range: refused in the form, nothing is sent.
  await hours.fill('169');
  await page.getByRole('button', { name: 'Save deadline' }).click();
  await expect(page.locator('#cancellation-notice-hours-error')).toBeVisible();
  expect(state.noticeHours).toBe(24);

  await hours.fill('96');
  await page.getByRole('button', { name: 'Save deadline' }).click();
  await expect(page.getByText('Deadline saved. Customers see it right away.')).toBeVisible();
  expect(state.noticeHours).toBe(96);

  // Thursday's visit is now less than 96 hours away.
  await page.goto('/customer?testRole=CUSTOMER');
  await expect(nextVisit(page)).toContainText("It's too late to cancel online.");
  await expect(page.getByText('up to 96 hours before your visit', { exact: false })).toBeVisible();
});

test('My account is in French too', async ({ page }) => {
  await mockApis(page);
  await page.addInitScript(() => localStorage.setItem('mcbh.language', 'fr'));

  await page.goto('/customer?testRole=CUSTOMER');

  await expect(page.getByRole('heading', { name: 'Mon compte', level: 1 })).toBeVisible();
  await expect(nextVisit(page)).toContainText('Prochaine visite');
  await expect(nextVisit(page)).toContainText(/jeudi 7 janvier 2027/);
  await expect(page.getByRole('columnheader', { name: 'Statut' })).toBeVisible();
});

test('only customers can open My account', async ({ page }) => {
  await mockApis(page);

  await page.goto('/customer?testRole=BARBER');

  await expect(page.getByRole('heading', { name: 'My account', level: 1 })).toHaveCount(0);
});
