import { test, expect, Page } from '@playwright/test';

// MCBH-24 CUST-02: visitors see the team. Choosing a barber while booking is in booking.e2e.ts (CUST-04).
const haircut = '11111111-1111-4111-8111-111111111111';
const sam = {
  barberId: 'barber-sam',
  firstName: 'Sam',
  lastName: 'Fade',
  bio: 'Skin fades and beard trims.',
  profilePhotoUrl: null,
  serviceIds: [haircut],
};
const lea = {
  barberId: 'barber-lea',
  firstName: 'Léa',
  lastName: 'Curl',
  bio: null,
  profilePhotoUrl: null,
  serviceIds: [haircut],
};

/** Answers GET /api/v1/barbers/active (with or without ?serviceId=) and remembers the URLs asked for. */
async function mockActiveBarbers(page: Page, barbers: object[], status = 200): Promise<URL[]> {
  const calls: URL[] = [];
  // The trailing * matters: without it the pattern does not match a URL that has a query string.
  await page.route('**/api/v1/barbers/active*', (route) => {
    calls.push(new URL(route.request().url()));
    return status === 200 ? route.fulfill({ json: barbers }) : route.fulfill({ status, json: {} });
  });
  return calls;
}

test('a visitor who is not logged in can see the barbers', async ({ page }) => {
  const calls = await mockActiveBarbers(page, [sam, lea]);

  await page.goto('/barbers');

  await expect(page.getByRole('heading', { name: 'Our barbers' })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Sam Fade' })).toBeVisible();
  await expect(page.getByText('Skin fades and beard trims.')).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Léa Curl' })).toBeVisible();
  await expect(page.getByText('LC', { exact: true })).toBeVisible(); // initials when there is no photo
  await expect(page.getByRole('link', { name: 'Book an appointment' })).toHaveAttribute(
    'href',
    '/services',
  ); // booking starts by choosing a service
  expect(calls[0].searchParams.has('serviceId')).toBe(false); // the public list is not filtered
});

test('the barbers page shows an error when the server fails', async ({ page }) => {
  await mockActiveBarbers(page, [], 500);
  await page.goto('/barbers');

  await expect(page.getByRole('alert')).toHaveText(
    "We couldn't load the barbers. Please try again.",
  );
});
